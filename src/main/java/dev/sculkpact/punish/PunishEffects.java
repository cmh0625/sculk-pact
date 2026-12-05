package dev.sculkpact.punish;

import dev.sculkpact.SculkPact;
import dev.sculkpact.SculkPactConfig;
import dev.sculkpact.entity.EchoTrader;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 警觉分档惩罚效果（服务端，逐 tick 由 {@link AlertStateMachine} 驱动）。
 *
 * <p>三档与总开关均受 {@link SculkPactConfig} 控制，关闭即跳过对应档：</p>
 * <ul>
 *   <li><b>低档 LOW</b>：让附近原版幽匿尖啸体（{@link SculkShriekerBlockEntity}）尝试激活/播尖啸音效。
 *       复用原版 {@code tryRespond(ServerLevel)}，不覆盖原版触发条件（其内部自行判定可否响应）。</li>
 *   <li><b>中档 MID</b>：对附近玩家施加原版 {@link MobEffects#DARKNESS} /
 *       {@link MobEffects#MOVEMENT_SLOWDOWN}，并按配置强度施加音爆伤害
 *       （复用原版 {@code DamageSources.sonicBoom} 伤害源）。</li>
 *   <li><b>高档 HIGH</b>：在交易者附近按配置距离生成原版监守者
 *       （{@link EntityType#WARDEN}）。</li>
 * </ul>
 *
 * <p>各档均带冷却，避免每 tick 重复触发造成性能与体验问题。本类仅引用服务端/通用类。</p>
 */
public final class PunishEffects {
    private static final int SHRIEK_COOLDOWN_TICKS = 60;
    private static final int SONIC_BOOM_COOLDOWN_TICKS = 40;
    private static final int WARDEN_COOLDOWN_TICKS = 600;

    /** 按 trader 实体 id 记录的冷却剩余 tick。 */
    private static final Map<Integer, int[]> COOLDOWNS = new ConcurrentHashMap<>();

    private PunishEffects() {
    }

    /**
     * 对某 trader 施加当前档位惩罚。由 {@link EchoTrader#tick()} 在服务端逐 tick 调用。
     *
     * @param trader 服务端 EchoTrader
     * @param tier   当前档位
     */
    public static void apply(EchoTrader trader, AlertStateMachine.Tier tier) {
        if (trader == null || trader.isRemoved()) {
            return;
        }
        SculkPactConfig cfg = SculkPactConfig.get();
        if (!cfg.punishEnabled() || tier == AlertStateMachine.Tier.NONE) {
            return;
        }
        Level level = trader.level();
        if (level.isClientSide()) {
            return;
        }

        int[] cooldown = COOLDOWNS.computeIfAbsent(trader.getId(), k -> new int[3]);
        // 冷却递减（仅在有档位时）。
        if (tier != AlertStateMachine.Tier.NONE) {
            for (int i = 0; i < cooldown.length; i++) {
                if (cooldown[i] > 0) {
                    cooldown[i]--;
                }
            }
        }

        try {
            switch (tier) {
                case LOW -> applyLow(trader, level, cfg, cooldown[0]);
                case MID -> applyMid(trader, level, cfg, cooldown[1]);
                case HIGH -> applyHigh(trader, level, cfg, cooldown[2]);
                case NONE -> {
                }
            }
        } catch (Throwable t) {
            SculkPact.LOGGER.warn("Sculk Pact punish effect failed for trader {}", trader.getId(), t);
        }
    }

    /** 低档：让附近原版尖啸体尝试响应（播尖啸音效/激活，不覆盖原版条件）。 */
    private static void applyLow(EchoTrader trader, Level level, SculkPactConfig cfg, int cooldown) {
        if (!cfg.tierLowEnabled() || cooldown > 0) {
            return;
        }
        int radius = Math.max(0, cfg.shriekRadius());
        BlockPos traderPos = trader.blockPosition();
        boolean triggered = false;
        for (int x = -radius; x <= radius && !triggered; x++) {
            for (int y = -radius; y <= radius && !triggered; y++) {
                for (int z = -radius; z <= radius && !triggered; z++) {
                    BlockPos pos = traderPos.offset(x, y, z);
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof SculkShriekerBlockEntity) {
                        // 复用原版逻辑；tryRespond 内部自行判断可否响应，不覆盖原版触发条件。
                        ((SculkShriekerBlockEntity) be).tryRespond((net.minecraft.server.level.ServerLevel) level);
                        triggered = true;
                    }
                }
            }
        }
        if (triggered) {
            COOLDOWNS.get(trader.getId())[0] = SHRIEK_COOLDOWN_TICKS;
        }
    }

    /** 中档：对附近玩家施加黑暗/缓慢，并按强度施加音爆伤害。 */
    private static void applyMid(EchoTrader trader, Level level, SculkPactConfig cfg, int cooldown) {
        if (!cfg.tierMidEnabled()) {
            return;
        }
        float intensity = cfg.tierMidIntensity();
        AABB box = trader.getBoundingBox().inflate(cfg.radius());

        // 效果：每 tick 刷新时长，保持中档期间持续施加（强度影响时长倍率）。
        int darknessDur = (int) Math.max(20, cfg.darknessDuration() * intensity);
        int slowDur = (int) Math.max(20, cfg.slownessDuration() * intensity);
        for (Player player : level.getEntitiesOfClass(Player.class, box)) {
            if (player.isSpectator()) {
                continue;
            }
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, darknessDur));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowDur,
                    cfg.slownessAmplifier()));
        }

        // 音爆伤害：按冷却节流，强度可配。
        if (cooldown > 0) {
            return;
        }
        float damage = cfg.sonicBoomDamage() * intensity;
        if (damage <= 0.0F) {
            return;
        }
        var source = level.damageSources().sonicBoom(trader);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (living.isSpectator()) {
                continue;
            }
            living.hurt(source, damage);
        }
        int[] cd = COOLDOWNS.get(trader.getId());
        if (cd != null) {
            cd[1] = SONIC_BOOM_COOLDOWN_TICKS;
        }
    }

    /** 高档：在交易者附近按配置距离生成原版监守者。 */
    private static void applyHigh(EchoTrader trader, Level level, SculkPactConfig cfg, int cooldown) {
        if (!cfg.tierHighEnabled() || !cfg.wardenEnabled() || cooldown > 0) {
            return;
        }
        int distance = Math.max(1, cfg.wardenDistance());
        BlockPos traderPos = trader.blockPosition();
        // 在 trader 周围 8 个方向尝试找一个空气位置生成，保持与 trader 的距离。
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(i * 45.0);
            int dx = (int) Math.round(distance * Math.cos(angle));
            int dz = (int) Math.round(distance * Math.sin(angle));
            BlockPos pos = traderPos.offset(dx, 0, dz);
            double x = traderPos.getX() + dx;
            double z = traderPos.getZ() + dz;
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                continue;
            }
            net.minecraft.world.entity.monster.warden.Warden warden =
                    EntityType.WARDEN.create(level);
            if (warden == null) {
                continue;
            }
            warden.moveTo(x, pos.getY(), z, 0.0F, 0.0F);
            level.addFreshEntity(warden);
            int[] cd = COOLDOWNS.get(trader.getId());
            if (cd != null) {
                cd[2] = WARDEN_COOLDOWN_TICKS;
            }
            SculkPact.LOGGER.info("Sculk Pact spawned a Warden near echo_trader {}", trader.getId());
            return;
        }
    }
}
