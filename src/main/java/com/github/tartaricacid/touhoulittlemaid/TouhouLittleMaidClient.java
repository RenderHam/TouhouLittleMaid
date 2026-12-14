package com.github.tartaricacid.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.client.MaidEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class TouhouLittleMaidClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TouhouLittleMaid.LOGGER.info("Touhou Little Maid client initializing");
        EntityRendererRegistry.register(ModEntities.MAID, MaidEntityRenderer::new);
    }
}
