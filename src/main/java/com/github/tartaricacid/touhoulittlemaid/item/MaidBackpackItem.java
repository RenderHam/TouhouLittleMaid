package com.github.tartaricacid.touhoulittlemaid.item;

import net.minecraft.world.item.Item;

/**
 * Storage backpack equippable on a maid by right-clicking her while holding it.
 * Tier 1/2/3 maps to 6/18/30 extra slots (reference: small/middle/big backpack).
 */
public class MaidBackpackItem extends Item {
    private final int tier;

    public MaidBackpackItem(int tier) {
        super(new Properties().stacksTo(1));
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }
}
