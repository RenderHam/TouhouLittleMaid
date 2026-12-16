package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Single creative tab holding every mod item (reference: InitCreativeTabs). */
public final class ModItemGroups {
    private ModItemGroups() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TouhouLittleMaid.id("main"),
                CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                        .title(Component.translatable("item_group.touhou_little_maid.main"))
                        .icon(() -> new ItemStack(ModItems.MAID_SPAWN_EGG))
                        .displayItems((params, output) -> {
                            output.accept(ModItems.MAID_SPAWN_EGG);
                            output.accept(ModItems.SMART_SLAB_INIT);
                            output.accept(ModItems.SMART_SLAB_EMPTY);
                            output.accept(ModItems.SMART_SLAB_HAS_MAID);
                            output.accept(ModItems.MAID_BACKPACK_SMALL);
                            output.accept(ModItems.MAID_BACKPACK_MIDDLE);
                            output.accept(ModItems.MAID_BACKPACK_BIG);
                            output.accept(ModItems.ITEM_MAGNET_BAUBLE);
                            output.accept(ModItems.FALL_PROTECT_BAUBLE);
                            output.accept(ModItems.FIRE_PROTECT_BAUBLE);
                        })
                        .build());
    }
}
