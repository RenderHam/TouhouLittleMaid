package com.github.tartaricacid.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.advancement.GiveSmartSlabConfigTrigger;
import com.github.tartaricacid.touhoulittlemaid.loot.SetInitMaidOwnerFunction;
import com.github.tartaricacid.touhoulittlemaid.network.ModPayloads;
import com.github.tartaricacid.touhoulittlemaid.registry.ModEntities;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItemGroups;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import com.github.tartaricacid.touhoulittlemaid.registry.ModMenus;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TouhouLittleMaid implements ModInitializer {
    public static final String MOD_ID = "touhou_little_maid";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Touhou Little Maid initializing (Fabric rewrite)");
        ModEntities.register();
        ModItems.register();
        ModItemGroups.register();
        ModMenus.register();
        ModPayloads.register();
        CriteriaTriggers.register(GiveSmartSlabConfigTrigger.INSTANCE);
        SetInitMaidOwnerFunction.register(id("set_init_maid_owner"));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                GiveSmartSlabConfigTrigger.INSTANCE.trigger(handler.getPlayer()));
    }
}
