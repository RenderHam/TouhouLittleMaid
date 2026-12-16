package com.github.tartaricacid.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.client.MaidEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.MaidScreen;
import com.github.tartaricacid.touhoulittlemaid.network.ModPayloads;
import com.github.tartaricacid.touhoulittlemaid.registry.ModEntities;
import com.github.tartaricacid.touhoulittlemaid.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;

public class TouhouLittleMaidClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TouhouLittleMaid.LOGGER.info("Touhou Little Maid client initializing");
        EntityRendererRegistry.register(ModEntities.MAID, MaidEntityRenderer::new);
        ModPayloads.registerClient();
        ScreenRegistry.register(ModMenus.MAIN, MaidScreen::new);
        ScreenRegistry.register(ModMenus.BACKPACK, MaidScreen::new);
        ScreenRegistry.register(ModMenus.BAUBLE, MaidScreen::new);
        ScreenRegistry.register(ModMenus.CONFIG, MaidScreen::new);
        ScreenRegistry.register(ModMenus.TASK, MaidScreen::new);
        ScreenRegistry.register(ModMenus.ATTACK_LIST, MaidScreen::new);
    }
}
