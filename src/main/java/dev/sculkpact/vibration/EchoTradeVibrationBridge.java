package dev.sculkpact.vibration;

import dev.sculkpact.SculkPact;
import dev.sculkpact.SculkPactConfig;
import dev.sculkpact.entity.EchoTrader;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 振动（GameEvent）→ 权重折算 → echo/alert 的服务端桥接。
 *
 * <p>由 {@code dev.sculkpact.mixin.ServerLevelGameEventMixin} 在 {@link ServerLevel#gameEvent}
 * 的 HEAD <b>附加</b>转发（不取消、不改变原版逻辑），因此不抢夺原版感测体/监守者处理权。</p>
 *
 * <p>性能：仅做一次半径包围盒查询，无匹配 trader 立即返回；距离用平方比较避免开方。</p>
 */
public final class EchoTradeVibrationBridge {
    private EchoTradeVibrationBridge() {
    }

    /**
     * 单次游戏事件分发入口。
     *
     * @param level 事件所在服务端世界（不可为 null 语义上由 mixin 保证）
     * @param event 事件持有的 Holder（注册 id 由 BuiltInRegistries.GAME_EVENT 反查）
     * @param pos   事件位置
     */
    public static void onGameEvent(ServerLevel level, Holder<GameEvent> event, Vec3 pos) {
        if (level == null || event == null || pos == null) {
            return;
        }
        SculkPactConfig cfg = SculkPactConfig.get();
        double radius = cfg.radius();
        double radiusSqr = radius * radius;

        List<EchoTrader> traders = level.getEntitiesOfClass(EchoTrader.class,
                new AABB(pos.x - radius, pos.y - radius, pos.z - radius,
                        pos.x + radius, pos.y + radius, pos.z + radius));
        if (traders.isEmpty()) {
            return;
        }

        String eventId = gameEventId(event);
        int echo = TradeWeights.echoFor(eventId);
        int alert = TradeWeights.alertFor(eventId);

        if (echo <= 0 && alert <= 0) {
            if (cfg.logUnknownEvents()) {
                SculkPact.LOGGER.info("Unrecognized game event {} at {} (echo=0, alert=0)", eventId, pos);
            }
            return;
        }

        for (EchoTrader trader : traders) {
            if (trader == null || trader.isRemoved()) {
                continue;
            }
            if (trader.level() != level) {
                continue;
            }
            if (trader.distanceToSqr(pos) > radiusSqr) {
                continue;
            }
            trader.addEcho(echo, eventId);
            trader.addAlert(alert);
        }
    }

    /** GameEvent 的注册 id 字符串（如 {@code minecraft:step}）；不可识别返回空串。 */
    private static String gameEventId(Holder<GameEvent> event) {
        try {
            ResourceLocation id = BuiltInRegistries.GAME_EVENT.getKey(event.value());
            return id == null ? "" : id.toString();
        } catch (Exception e) {
            return "";
        }
    }
}