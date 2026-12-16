package com.github.tartaricacid.touhoulittlemaid.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Bauble items that fit the maid's bauble tab.
 *
 * <p>{@code durability > 0} marks a protect bauble that wears out each time it blocks damage
 * (reference: {@code ItemDamageableBauble}); {@code 0} is a plain non-wearing bauble
 * (reference: {@code ItemNormalBauble}).
 */
public class BaubleItem extends Item {
    public BaubleItem(int durability) {
        super(durability > 0 ? new Properties().durability(durability) : new Properties().stacksTo(1));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
