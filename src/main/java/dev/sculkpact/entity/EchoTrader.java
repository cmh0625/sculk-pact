package dev.sculkpact.entity;

import dev.sculkpact.SculkPact;
import dev.sculkpact.SculkPactConfig;
import dev.sculkpact.menu.EchoTradeMenu;
import dev.sculkpact.net.SculkPactNetworking;
import dev.sculkpact.punish.AlertStateMachine;
import dev.sculkpact.punish.PunishEffects;
import dev.sculkpact.registry.ModMenuTypes;
import dev.sculkpact.trade.TradeTable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

/**
 * 回响交易者 EchoTrader（服务端权威）。
 *
 * <p>静立不寻路；双计量（回声值 Echo / 警觉值 Alert）持久化于 NBT；
 * 服务端每 tick 按配置衰减 Alert 并驱动警觉分档惩罚；潜行 + 右键打开兑换 GUI
 * （{@link EchoTradeMenu}，服务端权威）。</p>
 */
public class EchoTrader extends PathfinderMob {
    private static final String NBT_ECHO = "Echo";
    private static final String NBT_ALERT = "Alert";

    private int echo;
    private float alert;

    /** 单 tick 回声增益累计（用于 maxGainPerTick 钳制）。 */
    private long lastEchoTick = Long.MIN_VALUE;
    private int echoGainedThisTick;

    /** 同一事件类型的单 tick 累计（用于 sameTypeStacking 钳制）。 */
    private String lastEventTypeKey = "";
    private long lastEventTypeTick = Long.MIN_VALUE;
    private int typeGainedThisTick;

    /** 警觉分档状态机（每实体一个，滞回判定，避免边界抖动）。 */
    private final AlertStateMachine alertState = new AlertStateMachine();

    /** 公开只读访问器：当前警觉档位，供 /sculkpact traders 等工具命令使用。 */
    public AlertStateMachine.Tier currentTier() {
        return alertState.current();
    }

    public EchoTrader(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    /** 供 FabricDefaultAttributeRegistry 使用的静态属性构造器。 */
    public static AttributeSupplier.Builder createAttributes() {
        return EchoTraderAttributes.createAttributes();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level);
    }

    /** 静立：不装载任何 AI 目标。 */
    @Override
    protected void registerGoals() {
    }

    // ---- 生命周期 ----

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            decayAlert();
            // 逐 tick 驱动警觉分档状态机与惩罚（服务端权威）。
            AlertStateMachine.Tier tier = alertState.tick(this);
            PunishEffects.apply(this, tier);
        } else {
            spawnEchoParticles();
        }
    }

    /** 客户端每 tick 按概率发回声粒子（复用原版 SCULK_SOUL，不新增粒子定义）。 */
    private void spawnEchoParticles() {
        if (getRandom().nextInt(8) != 0) {
            return;
        }
        double x = getX();
        double y = getY() + 0.2;
        double z = getZ();
        level().addParticle(ParticleTypes.SCULK_SOUL, x, y, z, 0.0, 0.02, 0.0);
    }

    /** 服务端每 tick 衰减警觉值，不降到 0 以下。 */
    private void decayAlert() {
        float decay = SculkPactConfig.get().alertDecayPerTick();
        if (decay > 0.0F && alert > 0.0F) {
            alert = Math.max(0.0F, alert - decay);
        }
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    // ---- 持久化 ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(NBT_ECHO, echo);
        tag.putFloat(NBT_ALERT, alert);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        echo = tag.contains(NBT_ECHO) ? tag.getInt(NBT_ECHO) : 0;
        alert = tag.contains(NBT_ALERT) ? tag.getFloat(NBT_ALERT) : 0.0F;
    }

    // ---- 双计量 ----

    public int getEcho() {
        return echo;
    }

    public void setEcho(int value) {
        echo = Math.max(0, value);
    }

    public float getAlert() {
        return alert;
    }

    public void setAlert(float value) {
        alert = Math.max(0.0F, value);
    }

    public void addEcho(int amount) {
        addEcho(amount, "");
    }

    /**
     * 增加回声值（服务端）。按 maxGainPerTick 与 sameTypeStacking 做单 tick 钳制。
     *
     * @param amount   期望增益
     * @param eventKey 事件注册 id（如 minecraft:step），用于同类叠加判定；空串表示不参与
     */
    public void addEcho(int amount, String eventKey) {
        if (amount <= 0) {
            return;
        }
        SculkPactConfig cfg = SculkPactConfig.get();
        long now = level().getGameTime();

        if (now != lastEchoTick) {
            lastEchoTick = now;
            echoGainedThisTick = 0;
        }

        int gain = amount;

        int maxGain = cfg.maxGainPerTick();
        if (maxGain > 0) {
            gain = Math.min(gain, Math.max(0, maxGain - echoGainedThisTick));
        }

        String key = eventKey == null ? "" : eventKey;
        if (!key.isEmpty()) {
            if (now != lastEventTypeTick || !key.equals(lastEventTypeKey)) {
                lastEventTypeTick = now;
                lastEventTypeKey = key;
                typeGainedThisTick = 0;
            }
            int stacking = cfg.sameTypeStacking();
            if (stacking > 0) {
                gain = Math.min(gain, Math.max(0, stacking - typeGainedThisTick));
            }
            typeGainedThisTick += gain;
        }

        if (gain <= 0) {
            return;
        }
        echoGainedThisTick += gain;
        echo = (int) Math.min(Integer.MAX_VALUE, (long) echo + gain);
        if (cfg.debug() && cfg.debugLogVibration() && gain > 0) {
            SculkPact.LOGGER.debug("[sculkpact] EchoTrader@{} +{} echo (event={}, gained={}→{}, trader now echo={}, alert={})",
                    getId(), gain, key, amount, gain, echo, alert);
        }
    }

    public void addAlert(float amount) {
        if (amount <= 0.0F) {
            return;
        }
        SculkPactConfig cfg = SculkPactConfig.get();
        alert = Math.min(1_000_000.0F, alert + amount);
        if (cfg.debug()) {
            SculkPact.LOGGER.debug("[sculkpact] EchoTrader@{} +{} alert → now alert={}", getId(), amount, alert);
        }
    }

    /**
     * C2 兑换入口占位：原子消费回声值。{@code synchronized} 保证两人同时点击同一条目
     * 不会重复消费（服务端权威，回声不足绝不放行）。
     *
     * @return true = 已扣减；false = 回声不足，未扣减
     */
    public synchronized boolean tryConsumeEcho(int cost) {
        if (cost <= 0) {
            return true;
        }
        if (echo < cost) {
            if (SculkPactConfig.get().debug()) {
                SculkPact.LOGGER.debug("[sculkpact] EchoTrader@{} CONSUME FAIL need={}, have={}", getId(), cost, echo);
            }
            return false;
        }
        echo -= cost;
        if (SculkPactConfig.get().debug()) {
            SculkPact.LOGGER.debug("[sculkpact] EchoTrader@{} CONSUME OK cost={}, remain={}", getId(), cost, echo);
        }
        return true;
    }

    // ---- 交互 ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) {
            return InteractionResult.sidedSuccess(true);
        }
        if (player.isSecondaryUseActive()) {
            // 静行 + 右键：打开兑换 GUI（服务端权威菜单，携带本 trader 引用）。
            player.openMenu(new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("screen.sculkpact.echo_trade.title");
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                    return new EchoTradeMenu(ModMenuTypes.ECHO_TRADE, containerId, inventory, EchoTrader.this);
                }
            });
            // 打开时把当前可交易条目列表推送给客户端（客户端据此渲染与解锁判定）。
            if (player instanceof ServerPlayer serverPlayer) {
                SculkPactNetworking.sendTradeList(serverPlayer, TradeTable.get().getEntries());
            }
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(Component.translatable(
                "message.sculkpact.echo_trader.info", echo, (int) alert), false);
        return InteractionResult.SUCCESS;
    }
}