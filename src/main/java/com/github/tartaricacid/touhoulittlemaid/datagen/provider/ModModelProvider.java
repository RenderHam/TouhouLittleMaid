package com.github.tartaricacid.touhoulittlemaid.datagen.provider;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.model.ModelTemplate;
import net.minecraft.data.models.model.TextureMapping;
import net.minecraft.data.models.model.TextureSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.google.gson.JsonElement;

/**
 * Flat {@code item/generated} models for every mod item, written through the datagen cache.
 *
 * <p>Vanilla's pipeline only auto-generates models for items it knows about, so each item is
 * registered explicitly here against its {@code textures/item/<name>.png}.
 */
public class ModModelProvider extends FabricModelProvider {
    private static final ModelTemplate GENERATED = new ModelTemplate(
            Optional.of(new ResourceLocation("item/generated")), Optional.empty(), TextureSlot.LAYER0);

    private static final Item[] ITEMS = {
            ModItems.MAID_SPAWN_EGG,
            ModItems.SMART_SLAB_INIT,
            ModItems.SMART_SLAB_EMPTY,
            ModItems.SMART_SLAB_HAS_MAID,
            ModItems.MAID_BACKPACK_SMALL,
            ModItems.MAID_BACKPACK_MIDDLE,
            ModItems.MAID_BACKPACK_BIG,
            ModItems.ITEM_MAGNET_BAUBLE,
            ModItems.FALL_PROTECT_BAUBLE,
            ModItems.FIRE_PROTECT_BAUBLE,
    };

    private final FabricDataOutput output;
    private CachedOutput cache;
    private final List<CompletableFuture<?>> pending = new ArrayList<>();

    public ModModelProvider(FabricDataOutput output) {
        super(output);
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        this.cache = cachedOutput;
        this.pending.clear();
        // generateItemModels runs synchronously inside super.run(), filling `pending`.
        return super.run(cachedOutput)
                .thenCompose(ignored -> CompletableFuture.allOf(pending.toArray(new CompletableFuture<?>[]{})))
                .whenComplete((result, error) -> this.cache = null);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators generator) {
        // The mod has no blocks yet.
    }

    @Override
    public void generateItemModels(ItemModelGenerators generator) {
        for (Item item : ITEMS) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            GENERATED.create(new ResourceLocation(id.getNamespace(), "item/" + id.getPath()),
                    TextureMapping.layer0(item), this::saveModel);
        }
    }

    private void saveModel(ResourceLocation id, Supplier<JsonElement> json) {
        var path = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                .resolve(id.getNamespace())
                .resolve("models")
                .resolve(id.getPath() + ".json");
        pending.add(DataProvider.saveStable(cache, json.get(), path));
    }
}
