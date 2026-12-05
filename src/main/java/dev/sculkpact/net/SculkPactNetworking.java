package dev.sculkpact.net;

import dev.sculkpact.SculkPact;
import dev.sculkpact.menu.EchoTradeResult;
import dev.sculkpact.trade.TradeEntry;
import dev.sculkpact.trade.TradeTable;
import dev.sculkpact.entity.EchoTrader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 交易网络层（fabric-networking-api-v1，1.21.1 新 payload API）。
 *
 * <p>1.21.1 的 Fabric networking 已切换到 {@link CustomPacketPayload} + {@link StreamCodec}：
 * 键名方式为 {@code CustomPacketPayload.createType("sculkpact:xxx")}，注册经
 * {@link PayloadTypeRegistry#playC2S()} / {@code playS2C()}，接收经
 * {@code ServerPlayNetworking.registerGlobalReceiver(Type, handler)}（经 javap 核实）。</p>
 *
 * <p>本类只引用服务端/通用类，<b>不</b>引用任何 {@code net.minecraft.client.*}，
 * 因此可被服务端主入口安全加载。客户端侧的注册与回执处理放在客户端专用类
 * {@code dev.sculkpact.client.SculkPactClientNetworking}，避免服务端加载客户端类。</p>
 *
 * <p>权威判定在服务端：收到请求 → 校验解锁 + {@code tryConsumeEcho(cost)} →
 * 成功才 {@code player.getInventory().add(...)}，失败回拒绝回执且不产物品。</p>
 */
public final class SculkPactNetworking {
    private SculkPactNetworking() {
    }

    // ---- payload 类型与编解码 ----

    /**
     * 载荷类型 id。1.21.1 的 {@code CustomPacketPayload.createType(String)} 只接受
     * <b>路径</b>（不接受 {@code ns:path}），内部走 {@code ResourceLocation.withDefaultNamespace}
     * 加 {@code minecraft:} 前缀；传 {@code "sculkpact:xxx"} 会因路径含 {@code :} 直接抛
     * {@link net.minecraft.ResourceLocationException}。因此这里用斜杠路径。
     */

    /** C2S：客户端点击条目 → 服务端请求兑换。 */
    public static final CustomPacketPayload.Type<TradeRequestPayload> TRADE_REQUEST =
            CustomPacketPayload.createType("sculkpact/trade_request");

    /** S2C：服务端兑换结果回执（成功/拒绝）。 */
    public static final CustomPacketPayload.Type<TradeResultPayload> TRADE_RESULT =
            CustomPacketPayload.createType("sculkpact/trade_result");

    /** S2C：服务端在菜单打开时推送当前可交易条目列表。 */
    public static final CustomPacketPayload.Type<TradeListPayload> TRADE_LIST =
            CustomPacketPayload.createType("sculkpact/trade_list");

    public static final StreamCodec<RegistryFriendlyByteBuf, TradeRequestPayload> TRADE_REQUEST_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeInt(payload.traderId());
                        buf.writeResourceLocation(payload.entryId());
                    },
                    buf -> new TradeRequestPayload(buf.readInt(), buf.readResourceLocation()));

    public static final StreamCodec<RegistryFriendlyByteBuf, TradeResultPayload> TRADE_RESULT_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBoolean(payload.success());
                        buf.writeUtf(payload.messageKey());
                        buf.writeInt(payload.echo());
                        buf.writeInt(payload.alert());
                    },
                    buf -> new TradeResultPayload(
                            buf.readBoolean(), buf.readUtf(), buf.readInt(), buf.readInt()));

    public static final StreamCodec<RegistryFriendlyByteBuf, TradeListPayload> TRADE_LIST_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeCollection(payload.entries(), (b, summary) -> {
                        b.writeResourceLocation(summary.id());
                        b.writeInt(summary.cost());
                        b.writeResourceLocation(summary.resultItem());
                        b.writeInt(summary.count());
                        b.writeInt(summary.unlockValue());
                    }),
                    buf -> new TradeListPayload(buf.readCollection(ArrayList::new, b -> new TradeSummary(
                            b.readResourceLocation(), b.readInt(), b.readResourceLocation(),
                            b.readInt(), b.readInt()))));

    /** C2S 请求载荷。 */
    public record TradeRequestPayload(int traderId, ResourceLocation entryId)
            implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TRADE_REQUEST;
        }
    }

    /** S2C 结果回执载荷。 */
    public record TradeResultPayload(boolean success, String messageKey, int echo, int alert)
            implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TRADE_RESULT;
        }
    }

    /** 单条可交易条目摘要（客户端渲染与解锁判定用）。 */
    public record TradeSummary(ResourceLocation id, int cost, ResourceLocation resultItem,
                               int count, int unlockValue) {
    }

    /** S2C 条目列表载荷。 */
    public record TradeListPayload(List<TradeSummary> entries) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TRADE_LIST;
        }
    }

    // ---- 客户端侧共享状态（纯数据，不含客户端类引用） ----

    private static final AtomicReference<List<TradeSummary>> CLIENT_TRADE_LIST =
            new AtomicReference<>(List.of());
    private static final AtomicReference<EchoTradeResult> CLIENT_RESULT = new AtomicReference<>();

    /** 客户端当前交易条目列表（由 S2C 列表载荷更新）。 */
    public static List<TradeSummary> getClientTradeList() {
        return CLIENT_TRADE_LIST.get();
    }

    /** 客户端更新交易条目列表（客户端专用类调用）。 */
    public static void setClientTradeList(List<TradeSummary> list) {
        CLIENT_TRADE_LIST.set(list == null ? List.of() : List.copyOf(list));
    }

    /** 客户端取出并清空最近一次兑换回执（客户端专用类写入，Screen 轮询）。 */
    public static EchoTradeResult pollClientResult() {
        return CLIENT_RESULT.getAndSet(null);
    }

    /** 客户端写入兑换回执（客户端专用类调用）。 */
    public static void setClientResult(EchoTradeResult result) {
        CLIENT_RESULT.set(result);
    }

    // ---- 注册 ----

    /**
     * 注册服务端网络层。仅在服务端环境调用（由主入口在 {@code onInitialize} 中调用）。
     * 客户端侧的注册见 {@code dev.sculkpact.client.SculkPactClientNetworking}。
     */
    public static void register() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
            return;
        }
        // 1.21.1：payload codec 必须先注册进全局 PayloadTypeRegistry，之后才能注册接收器。
        // （registerGlobalReceiver 内部会 assertPayloadType，未注册即抛 IllegalArgumentException。）
        registerServerTypes();
        ServerPlayNetworking.registerGlobalReceiver(TRADE_REQUEST, SculkPactNetworking::onTradeRequest);
        SculkPact.LOGGER.info("Sculk Pact server networking registered");
    }

    /** 服务端连接初始化时注册 payload 类型（C2S + S2C）。 */
    public static void registerServerTypes() {
        PayloadTypeRegistry.playC2S().register(TRADE_REQUEST, TRADE_REQUEST_CODEC);
        PayloadTypeRegistry.playS2C().register(TRADE_RESULT, TRADE_RESULT_CODEC);
        PayloadTypeRegistry.playS2C().register(TRADE_LIST, TRADE_LIST_CODEC);
    }

    /** 客户端连接初始化时注册 payload 类型（客户端专用类调用）。 */
    public static void registerClientTypes() {
        PayloadTypeRegistry.playC2S().register(TRADE_REQUEST, TRADE_REQUEST_CODEC);
        PayloadTypeRegistry.playS2C().register(TRADE_RESULT, TRADE_RESULT_CODEC);
        PayloadTypeRegistry.playS2C().register(TRADE_LIST, TRADE_LIST_CODEC);
    }

    // ---- 服务端处理 ----

    /** 服务端收到兑换请求：服务端权威结算。 */
    private static void onTradeRequest(TradeRequestPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        ServerLevel level = player.serverLevel();
        EchoTrader trader = level.getEntity(payload.traderId()) instanceof EchoTrader t ? t : null;
        if (trader == null || trader.isRemoved()) {
            sendResult(player, EchoTradeResult.failure(
                    "message.sculkpact.trade.no_trader", 0, 0));
            return;
        }

        TradeEntry entry = TradeTable.get().getById(payload.entryId()).orElse(null);
        if (entry == null) {
            sendResult(player, EchoTradeResult.failure(
                    "message.sculkpact.trade.unknown", trader.getEcho(), Math.round(trader.getAlert())));
            return;
        }
        if (!entry.isUnlocked(trader.getEcho())) {
            sendResult(player, EchoTradeResult.failure(
                    "message.sculkpact.trade.locked", trader.getEcho(), Math.round(trader.getAlert())));
            return;
        }
        // 原子扣减：回声不足绝不放行，且不产物品。
        if (!trader.tryConsumeEcho(entry.cost())) {
            sendResult(player, EchoTradeResult.failure(
                    "message.sculkpact.trade.insufficient", trader.getEcho(), Math.round(trader.getAlert())));
            return;
        }
        player.getInventory().add(entry.createResult());
        sendResult(player, EchoTradeResult.success(trader.getEcho(), Math.round(trader.getAlert())));
    }

    private static void sendResult(ServerPlayer player, EchoTradeResult result) {
        ServerPlayNetworking.send(player, new TradeResultPayload(
                result.success(), result.messageKey(), result.echo(), result.alert()));
    }

    /** 服务端在菜单打开时向客户端推送可交易条目列表。 */
    public static void sendTradeList(ServerPlayer player, List<TradeEntry> entries) {
        List<TradeSummary> list = new ArrayList<>();
        for (TradeEntry entry : entries) {
            int unlockValue = entry.unlock() == null ? 0 : entry.unlock().value();
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(entry.result().getItem());
            list.add(new TradeSummary(entry.id(), entry.cost(), itemId, entry.result().getCount(), unlockValue));
        }
        ServerPlayNetworking.send(player, new TradeListPayload(list));
    }
}
