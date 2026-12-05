package dev.sculkpact.client.model;

import dev.sculkpact.entity.EchoTrader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * 回响交易者模型（简洁自定义幽匿人形几何占位）。
 *
 * <p>以 {@link HumanoidModel} 为基座，用 {@link CubeListBuilder} 程序化构建
 * head / hat / body / 双臂 / 双腿，避免依赖外部模型 JSON 的加载链路。
 * 正式模型（Blockbench 源）留待后续替换，本版为几何占位。</p>
 *
 * <p>本类引用 {@code net.minecraft.client.*}，仅由客户端入口
 * {@code dev.sculkpact.client.SculkPactClient} 引用，服务端不加载。</p>
 */
public class EchoTraderModel extends HumanoidModel<EchoTrader> {

    public EchoTraderModel(Function<ResourceLocation, RenderType> renderType) {
        super(createRoot(), renderType);
    }

    private static ModelPart createRoot() {
        ModelPart head = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, 24.0F, -4.0F, 8, 8, 8, CubeDeformation.NONE));
        ModelPart hat = part(CubeListBuilder.create());
        ModelPart body = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, 12.0F, -2.0F, 8, 12, 4, CubeDeformation.NONE));
        ModelPart rightArm = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(4.0F, 12.0F, -2.0F, 4, 12, 4, CubeDeformation.NONE));
        ModelPart leftArm = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, 12.0F, -2.0F, 4, 12, 4, CubeDeformation.NONE));
        ModelPart rightLeg = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(0.0F, 0.0F, -2.0F, 4, 12, 4, CubeDeformation.NONE));
        ModelPart leftLeg = part(CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, 0.0F, -2.0F, 4, 12, 4, CubeDeformation.NONE));

        Map<String, ModelPart> children = new HashMap<>();
        children.put("head", head);
        children.put("hat", hat);
        children.put("body", body);
        children.put("right_arm", rightArm);
        children.put("left_arm", leftArm);
        children.put("right_leg", rightLeg);
        children.put("left_leg", leftLeg);
        return new ModelPart(List.of(), children);
    }

    private static ModelPart part(CubeListBuilder builder) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        for (CubeDefinition definition : builder.getCubes()) {
            cubes.add(definition.bake(0, 0));
        }
        return new ModelPart(cubes, Map.of());
    }
}
