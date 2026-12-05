package dev.sculkpact.menu;

import net.minecraft.resources.ResourceLocation;

/**
 * 兑换请求/结果封装（服务端权威判定后回执给客户端）。
 *
 * <p>请求由客户端发起（携带 trader 实体 id 与条目 id）；结果由服务端判定后回执，
 * 成功才产物品，失败仅回执消息键，客户端据此提示且不产物品。</p>
 */
public record EchoTradeResult(boolean success, String messageKey, int echo, int alert) {

    /** 成功回执。 */
    public static EchoTradeResult success(int echo, int alert) {
        return new EchoTradeResult(true, "message.sculkpact.trade.success", echo, alert);
    }

    /** 失败回执（不产物品）。 */
    public static EchoTradeResult failure(String messageKey, int echo, int alert) {
        return new EchoTradeResult(false, messageKey, echo, alert);
    }

    /** 条目标识（用于日志/调试）。 */
    public static String describe(ResourceLocation entryId) {
        return entryId == null ? "<null>" : entryId.toString();
    }
}
