package dev.sculkpact.mixin;

import dev.sculkpact.SculkPact;
import dev.sculkpact.vibration.EchoTradeVibrationBridge;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 {@link ServerLevel#gameEvent(Holder, Vec3, GameEvent.Context)} 的 HEAD 附加转发。
 *
 * <p>注入点签名已用 javap 核实（1.21.1 mojmap）：
 * {@code public void gameEvent(Holder<GameEvent>, Vec3, GameEvent.Context)}。
 * 不取消、不重写返回值，原版感测体/监守者逻辑照常执行。</p>
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelGameEventMixin {
    @Inject(method = "gameEvent", at = @At("HEAD"))
    private void sculkpact$onGameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context,
                                       CallbackInfo ci) {
        try {
            EchoTradeVibrationBridge.onGameEvent((ServerLevel) (Object) this, event, pos);
        } catch (Throwable t) {
            SculkPact.LOGGER.warn("Sculk Pact failed to handle game event", t);
        }
    }
}