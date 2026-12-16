package com.github.tartaricacid.touhoulittlemaid.datagen.provider;

import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import com.github.tartaricacid.touhoulittlemaid.registry.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

/** Item tags grouping the backpacks and baubles for future consumers (loot, compat, recipes). */
public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {
    public ModItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        getOrCreateTagBuilder(ModTags.MAID_BACKPACKS)
                .add(ModItems.MAID_BACKPACK_SMALL, ModItems.MAID_BACKPACK_MIDDLE, ModItems.MAID_BACKPACK_BIG);
        getOrCreateTagBuilder(ModTags.BAUBLES)
                .add(ModItems.ITEM_MAGNET_BAUBLE, ModItems.FALL_PROTECT_BAUBLE, ModItems.FIRE_PROTECT_BAUBLE);
    }
}
