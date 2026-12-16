package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Item tags produced by datagen. */
public final class ModTags {
    private ModTags() {
    }

    public static final TagKey<Item> MAID_BACKPACKS =
            TagKey.create(Registries.ITEM, TouhouLittleMaid.id("maid_backpacks"));
    public static final TagKey<Item> BAUBLES =
            TagKey.create(Registries.ITEM, TouhouLittleMaid.id("baubles"));
}
