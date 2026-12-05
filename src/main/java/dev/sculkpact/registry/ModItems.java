package dev.sculkpact.registry;

import dev.sculkpact.SculkPact;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/**
 * 物品注册（1.21.1 形态：ResourceLocation 构造器私有，用 fromNamespaceAndPath）。
 *
 * <p>注意：1.21.1 中物品只有归属某个 {@link CreativeModeTab} 才会出现在创造模式物品栏；
 * 仅注册到 {@link BuiltInRegistries#ITEM} 不会显示（会成「空气模组」）。故注册后通过
 * Fabric 的 {@link ItemGroupEvents} 把物品加入「工具与实用」标签页，并同时进入搜索。</p>
 */
public final class ModItems {
    public static final Item ECHO_FRAGMENT = new Item(new Item.Properties());

    private ModItems() {}

    public static void init() {
        Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(SculkPact.MOD_ID, "echo_fragment"), ECHO_FRAGMENT);

        // 加入创造模式「工具与实用」标签页，并进入搜索标签，否则物品栏不显示。
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(
                        ECHO_FRAGMENT, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
    }
}
