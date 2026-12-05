package dev.sculkpact.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * EchoTrader 默认属性注册辅助（骨架占位）。
 * PathfinderMob 继承自 Mob，用 Mob.createMobAttributes() 提供基础属性。
 */
public final class EchoTraderAttributes {
    private EchoTraderAttributes() {}

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.ARMOR, 10.0D);
    }
}
