package com.github.tartaricacid.touhoulittlemaid;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TouhouLittleMaid implements ModInitializer {
    public static final String MOD_ID = "touhou_little_maid";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Touhou Little Maid initializing (Fabric rewrite)");
    }
}
