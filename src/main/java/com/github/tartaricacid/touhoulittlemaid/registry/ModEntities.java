package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Entity registration for the Fabric rewrite. Mirrors the reference's InitEntities, minus Forge events. */
public final class ModEntities {
    private ModEntities() {
    }

    public static final net.minecraft.world.entity.EntityType<MaidEntity> MAID = MaidEntity.TYPE;

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, TouhouLittleMaid.id("maid"), MaidEntity.TYPE);
        FabricDefaultAttributeRegistry.register(MaidEntity.TYPE, MaidEntity.createAttributes());
    }
}
