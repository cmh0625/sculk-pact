package dev.sculkpact.client.render;

import dev.sculkpact.client.model.EchoTraderModel;
import dev.sculkpact.entity.EchoTrader;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 回响交易者渲染器。
 *
 * <p>继承 {@link HumanoidMobRenderer}（{@code EntityRenderer} 的子类），复用其旋转、缩放、
 * 阴影与名字标签逻辑；模型为 {@link EchoTraderModel} 的简洁幽匿人形占位，贴图自绘。</p>
 *
 * <p>本类引用 {@code net.minecraft.client.*}，仅由客户端入口引用，服务端不加载。</p>
 */
public class EchoTraderRenderer extends HumanoidMobRenderer<EchoTrader, EchoTraderModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("sculkpact", "textures/entity/echo_trader.png");

    public EchoTraderRenderer(EntityRendererProvider.Context context) {
        super(context, new EchoTraderModel(RenderType::entityCutout), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(EchoTrader entity) {
        return TEXTURE;
    }
}
