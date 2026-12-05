package dev.sculkpact.registry;

import dev.sculkpact.SculkPact;
import dev.sculkpact.entity.EchoTrader;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * 占位实体注册。骨架阶段仅注册 EntityType 并绑定默认属性；
 * AI/渲染由 C 阶段补全。
 */
public final class ModEntities {
    /**
     * 1.21.1 mojmap 签名（经 javap 核实）：
     * - ResourceLocation 构造器为 private，必须用 fromNamespaceAndPath；
     * - EntityType.Builder.build 接收完整 id 字符串，不接收 ResourceKey。
     */
    public static final EntityType<EchoTrader> ECHO_TRADER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(SculkPact.MOD_ID, "echo_trader"),
            EntityType.Builder.of(EchoTrader::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.9F)
                    .build(SculkPact.MOD_ID + ":echo_trader"));

    private ModEntities() {}

    public static void init() {
        FabricDefaultAttributeRegistry.register(ECHO_TRADER, EchoTrader.createAttributes());
    }
}