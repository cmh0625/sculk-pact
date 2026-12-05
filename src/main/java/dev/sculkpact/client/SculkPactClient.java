package dev.sculkpact.client;

import dev.sculkpact.SculkPact;
import dev.sculkpact.client.render.EchoTraderRenderer;
import dev.sculkpact.client.screen.EchoTradeScreen;
import dev.sculkpact.registry.ModEntities;
import dev.sculkpact.registry.ModMenuTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

/**
 * 客户端入口（ClientModInitializer）。
 *
 * <p>注册渲染器、交易 Screen 与客户端网络层。所有 {@code net.minecraft.client.*} 专用类
 * 只在此入口点被引用，服务端主入口不加载它们，避免服务端 ClassNotFound。</p>
 */
public class SculkPactClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SculkPactClientNetworking.register();
        EntityRendererRegistry.register(ModEntities.ECHO_TRADER, EchoTraderRenderer::new);
        MenuScreens.register(ModMenuTypes.ECHO_TRADE, EchoTradeScreen::new);
        SculkPact.LOGGER.info("Sculk Pact client initialized");
    }
}
