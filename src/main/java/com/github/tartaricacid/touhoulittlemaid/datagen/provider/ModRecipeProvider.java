package com.github.tartaricacid.touhoulittlemaid.datagen.provider;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

/**
 * Vanilla crafting recipes for the content slice.
 *
 * <p>The reference only ships altar recipes for these items (the altar lands post-P5); these
 * shaped recipes are the interim vanilla equivalents agreed for P4.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    public ModRecipeProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void buildRecipes(Consumer<FinishedRecipe> exporter) {
        // Backpack upgrade chain: chest + leather, then +4 leather, then +4 iron.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MAID_BACKPACK_SMALL)
                .pattern("LLL")
                .pattern("LCL")
                .pattern("LLL")
                .define('L', Items.LEATHER)
                .define('C', Items.CHEST)
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(exporter, TouhouLittleMaid.id("maid_backpack_small"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MAID_BACKPACK_MIDDLE)
                .pattern(" L ")
                .pattern("LSL")
                .pattern(" L ")
                .define('L', Items.LEATHER)
                .define('S', ModItems.MAID_BACKPACK_SMALL)
                .unlockedBy("has_small_backpack", has(ModItems.MAID_BACKPACK_SMALL))
                .save(exporter, TouhouLittleMaid.id("maid_backpack_middle"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MAID_BACKPACK_BIG)
                .pattern(" I ")
                .pattern("IBI")
                .pattern(" I ")
                .define('I', Items.IRON_INGOT)
                .define('B', ModItems.MAID_BACKPACK_MIDDLE)
                .unlockedBy("has_middle_backpack", has(ModItems.MAID_BACKPACK_MIDDLE))
                .save(exporter, TouhouLittleMaid.id("maid_backpack_big"));

        // Baubles: 4 of a themed material around a core item.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.FALL_PROTECT_BAUBLE)
                .pattern(" F ")
                .pattern("FLF")
                .pattern(" F ")
                .define('F', Items.FEATHER)
                .define('L', Items.LEATHER)
                .unlockedBy("has_feather", has(Items.FEATHER))
                .save(exporter, TouhouLittleMaid.id("fall_protect_bauble"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.FIRE_PROTECT_BAUBLE)
                .pattern(" M ")
                .pattern("MLM")
                .pattern(" M ")
                .define('M', Items.MAGMA_CREAM)
                .define('L', Items.LEATHER)
                .unlockedBy("has_magma_cream", has(Items.MAGMA_CREAM))
                .save(exporter, TouhouLittleMaid.id("fire_protect_bauble"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ITEM_MAGNET_BAUBLE)
                .pattern(" R ")
                .pattern("RIR")
                .pattern(" R ")
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(exporter, TouhouLittleMaid.id("item_magnet_bauble"));
    }
}
