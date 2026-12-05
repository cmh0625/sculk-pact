package dev.sculkpact;

import dev.sculkpact.command.SculkPactCommands;
import dev.sculkpact.net.SculkPactNetworking;
import dev.sculkpact.registry.ModEntities;
import dev.sculkpact.registry.ModItems;
import dev.sculkpact.registry.ModMenuTypes;
import dev.sculkpact.trade.TradeTableLoader;
import dev.sculkpact.vibration.TradeWeights;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 主入口（ModInitializer，双端通用）。
 * 调度：配置加载 → 物品/实体/菜单类型注册 → 网络层 → 数据驱动权重表/兑换表重载监听 → 命令注册。
 * 注意：本入口只加载服务端/通用类，客户端专用类（Screen/Model/Renderer）仅由
 * {@code dev.sculkpact.client.SculkPactClient} 引用。
 */
public class SculkPact implements ModInitializer {
    public static final String MOD_ID = "sculkpact";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        SculkPactConfig.load();
        ModItems.init();
        ModEntities.init();
        ModMenuTypes.init();
        SculkPactNetworking.register();
        TradeWeights.init();
        TradeTableLoader.init();
        SculkPactCommands.init();
        LOGGER.info("Sculk Pact initialized");
    }
}
