package com.github.tartaricacid.touhoulittlemaid.client;

import com.github.tartaricacid.touhoulittlemaid.entity.MonsterType;
import com.github.tartaricacid.touhoulittlemaid.network.ModPayloads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Attack monster-list editor: cycles FRIENDLY / NEUTRAL / HOSTILE per entity type. */
@Environment(EnvType.CLIENT)
public class AttackListScreen extends Screen {
    /** Updated by the S2C attack_list payload when a task tab is opened. */
    public static Map<ResourceLocation, MonsterType> LAST_RECEIVED = new HashMap<>();

    private static final List<ResourceLocation> TYPES = List.of(
            mc("zombie"), mc("skeleton"), mc("creeper"), mc("spider"), mc("enderman"),
            mc("witch"), mc("cow"), mc("pig"), mc("sheep"), mc("villager"));

    private final int entityId;
    private final Map<ResourceLocation, MonsterType> values = new HashMap<>();

    private static ResourceLocation mc(String path) {
        return new ResourceLocation("minecraft", path);
    }

    public AttackListScreen(int entityId) {
        super(Component.literal("Attack monster list"));
        this.entityId = entityId;
        values.putAll(LAST_RECEIVED);
    }

    @Override
    protected void init() {
        super.init();
        int x = width / 2 - 110;
        int y = 46;
        for (ResourceLocation type : TYPES) {
            Button[] holder = new Button[1];
            holder[0] = Button.builder(label(type), ignored -> {
                MonsterType next = values.getOrDefault(type, MonsterType.FRIENDLY).next();
                values.put(type, next);
                holder[0].setMessage(label(type));
                ModPayloads.sendAttackList(entityId, values);
            }).bounds(x, y, 220, 18).build();
            addRenderableWidget(holder[0]);
            y += 21;
        }
        addRenderableWidget(Button.builder(Component.literal("Done"), ignored -> onClose())
                .bounds(width / 2 - 40, y + 8, 80, 20).build());
    }

    private Component label(ResourceLocation type) {
        return Component.literal(type.getPath() + ": " + values.getOrDefault(type, MonsterType.FRIENDLY));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(font, "Click to cycle: FRIENDLY -> NEUTRAL -> HOSTILE", width / 2, 30, 0xAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
