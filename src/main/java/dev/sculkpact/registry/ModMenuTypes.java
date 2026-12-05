package dev.sculkpact.registry;

import dev.sculkpact.SculkPact;
import dev.sculkpact.menu.EchoTradeMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;

/**
 * 兑换菜单类型注册。
 *
 * <p>1.21.1 mojmap 签名（经 javap 核实）：
 * {@code MenuType} 位于 {@code net.minecraft.world.inventory}，构造器为
 * {@code MenuType(MenuSupplier<T>, FeatureFlagSet)}；注册经
 * {@code Registry.register(BuiltInRegistries.MENU, ResourceLocation, MenuType)}。
 * {@code MenuSupplier} 为函数式接口 {@code T create(int, Inventory)}，客户端依据
 * 同步包用它构造菜单实例（此时无 EchoTrader 引用，见 {@link EchoTradeMenu}）。</p>
 */
public final class ModMenuTypes {
    /** 注册 {@code sculkpact:echo_trade}。 */
    public static final MenuType<EchoTradeMenu> ECHO_TRADE = Registry.register(
            BuiltInRegistries.MENU,
            ResourceLocation.fromNamespaceAndPath(SculkPact.MOD_ID, "echo_trade"),
            new MenuType<>(ModMenuTypes::createClientMenu, FeatureFlagSet.of()));

    private ModMenuTypes() {
    }

    /** MenuType 的 MenuSupplier：客户端/同步包构造菜单时使用（无 trader 引用）。 */
    private static EchoTradeMenu createClientMenu(int containerId, Inventory inventory) {
        return new EchoTradeMenu(ECHO_TRADE, containerId, inventory);
    }

    /** 触发类加载与注册（静态字段在类初始化时完成注册）。 */
    public static void init() {
        // 注册由静态字段初始化完成；此处仅确保类被加载。
        SculkPact.LOGGER.info("Echo trade MenuType registered: {}", ECHO_TRADE);
    }
}
