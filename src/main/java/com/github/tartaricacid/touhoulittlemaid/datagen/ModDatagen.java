package com.github.tartaricacid.touhoulittlemaid.datagen;

import com.github.tartaricacid.touhoulittlemaid.datagen.provider.ModItemTagProvider;
import com.github.tartaricacid.touhoulittlemaid.datagen.provider.ModModelProvider;
import com.github.tartaricacid.touhoulittlemaid.datagen.provider.ModRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Fabric datagen entrypoint registered under the {@code datagen} key in fabric.mod.json. */
public class ModDatagen implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        FabricDataGenerator.Pack pack = generator.createPack();
        pack.addProvider(ModRecipeProvider::new);
        pack.addProvider(ModModelProvider::new);
        pack.addProvider(ModItemTagProvider::new);
    }
}
