package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.item.BaubleItem;
import com.github.tartaricacid.touhoulittlemaid.item.MaidBackpackItem;
import com.github.tartaricacid.touhoulittlemaid.item.SmartSlabItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Item registration: spawn egg, three smart slab states, three backpacks, three baubles. */
public final class ModItems {
    private ModItems() {
    }

    public static final Item MAID_SPAWN_EGG = new SpawnEggItem(ModEntities.MAID, 0xffffff, 0xffffff, new Item.Properties());
    public static final SmartSlabItem SMART_SLAB_INIT = new SmartSlabItem(SmartSlabItem.Type.INIT);
    public static final SmartSlabItem SMART_SLAB_EMPTY = new SmartSlabItem(SmartSlabItem.Type.EMPTY);
    public static final SmartSlabItem SMART_SLAB_HAS_MAID = new SmartSlabItem(SmartSlabItem.Type.HAS_MAID);
    public static final MaidBackpackItem MAID_BACKPACK_SMALL = new MaidBackpackItem(1);
    public static final MaidBackpackItem MAID_BACKPACK_MIDDLE = new MaidBackpackItem(2);
    public static final MaidBackpackItem MAID_BACKPACK_BIG = new MaidBackpackItem(3);
    public static final BaubleItem ITEM_MAGNET_BAUBLE = new BaubleItem(0);
    public static final BaubleItem FALL_PROTECT_BAUBLE = new BaubleItem(32);
    public static final BaubleItem FIRE_PROTECT_BAUBLE = new BaubleItem(128);

    public static void register() {
        register("maid_spawn_egg", MAID_SPAWN_EGG);
        register("smart_slab_init", SMART_SLAB_INIT);
        register("smart_slab_empty", SMART_SLAB_EMPTY);
        register("smart_slab_has_maid", SMART_SLAB_HAS_MAID);
        register("maid_backpack_small", MAID_BACKPACK_SMALL);
        register("maid_backpack_middle", MAID_BACKPACK_MIDDLE);
        register("maid_backpack_big", MAID_BACKPACK_BIG);
        register("item_magnet_bauble", ITEM_MAGNET_BAUBLE);
        register("fall_protect_bauble", FALL_PROTECT_BAUBLE);
        register("fire_protect_bauble", FIRE_PROTECT_BAUBLE);
    }

    private static void register(String path, Item item) {
        Registry.register(BuiltInRegistries.ITEM, TouhouLittleMaid.id(path), item);
    }
}
