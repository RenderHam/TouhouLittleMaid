package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.item.SmartSlabItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Item registration: the maid spawn egg and the three smart slab states. */
public final class ModItems {
    private ModItems() {
    }

    public static final Item MAID_SPAWN_EGG = new SpawnEggItem(ModEntities.MAID, 0xffffff, 0xffffff, new Item.Properties());
    public static final SmartSlabItem SMART_SLAB_INIT = new SmartSlabItem(SmartSlabItem.Type.INIT);
    public static final SmartSlabItem SMART_SLAB_EMPTY = new SmartSlabItem(SmartSlabItem.Type.EMPTY);
    public static final SmartSlabItem SMART_SLAB_HAS_MAID = new SmartSlabItem(SmartSlabItem.Type.HAS_MAID);

    public static void register() {
        register("maid_spawn_egg", MAID_SPAWN_EGG);
        register("smart_slab_init", SMART_SLAB_INIT);
        register("smart_slab_empty", SMART_SLAB_EMPTY);
        register("smart_slab_has_maid", SMART_SLAB_HAS_MAID);
    }

    private static void register(String path, Item item) {
        Registry.register(BuiltInRegistries.ITEM, TouhouLittleMaid.id(path), item);
    }
}
