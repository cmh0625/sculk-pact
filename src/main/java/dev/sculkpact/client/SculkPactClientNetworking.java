package dev.sculkpact.client;

import dev.sculkpact.menu.EchoTradeResult;
import dev.sculkpact.net.SculkPactNetworking;
import dev.sculkpact.net.SculkPactNetworking.TradeListPayload;
import dev.sculkpact.net.SculkPactNetworking.TradeResultPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * 客户端网络层注册与回执处理（客户端专用）。
 *
 * <p>把服务端回执（兑换结果、条目列表）写入 {@link SculkPactNetworking} 的客户端共享状态，
 * 由 {@code EchoTradeScreen} 读取。本类引用 {@code net.minecraft.client.*} 相关 API，
 * 仅由 {@link SculkPactClient} 引用，服务端不加载。</p>
 */
public final class SculkPactClientNetworking {
    private SculkPactClientNetworking() {
    }

    /** 注册客户端网络层（在客户端入口 {@code onInitializeClient} 调用）。 */
    public static void register() {
        // 1.21.1：payload codec 必须先注册，之后才能注册接收器。
        SculkPactNetworking.registerClientTypes();
        ClientPlayNetworking.registerGlobalReceiver(
                SculkPactNetworking.TRADE_RESULT, SculkPactClientNetworking::onTradeResult);
        ClientPlayNetworking.registerGlobalReceiver(
                SculkPactNetworking.TRADE_LIST, SculkPactClientNetworking::onTradeList);
    }

    private static void onTradeResult(TradeResultPayload payload, ClientPlayNetworking.Context context) {
        SculkPactNetworking.setClientResult(new EchoTradeResult(
                payload.success(), payload.messageKey(), payload.echo(), payload.alert()));
    }

    private static void onTradeList(TradeListPayload payload, ClientPlayNetworking.Context context) {
        SculkPactNetworking.setClientTradeList(payload.entries());
    }
}
