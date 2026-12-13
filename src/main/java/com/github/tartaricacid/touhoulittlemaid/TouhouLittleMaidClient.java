package com.github.tartaricacid.touhoulittlemaid;

import net.fabricmc.api.ClientModInitializer;

public class TouhouLittleMaidClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TouhouLittleMaid.LOGGER.info("Touhou Little Maid client initializing");
    }
}
