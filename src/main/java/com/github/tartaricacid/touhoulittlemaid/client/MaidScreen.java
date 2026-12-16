package com.github.tartaricacid.touhoulittlemaid.client;

import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.github.tartaricacid.touhoulittlemaid.entity.MaidTasks;
import com.github.tartaricacid.touhoulittlemaid.inventory.MaidMenu;
import com.github.tartaricacid.touhoulittlemaid.network.ModPayloads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Maid GUI: vanilla slot grids plus tab / task / config side buttons. */
@Environment(EnvType.CLIENT)
public class MaidScreen extends AbstractContainerScreen<MaidMenu> {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("textures/gui/container/generic_54.png");

    public MaidScreen(MaidMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 240;
    }

    @Override
    protected void init() {
        super.init();
        // Armor/hand slots occupy menu x=200-218; buttons sit in the 220-300 gap.
        int x = leftPos + 220;
        int y = topPos + 14;
        addRenderableWidget(button("Main", x, y, () -> open(MaidMenu.Tab.MAIN)));
        addRenderableWidget(button("Backpack", x, y + 22, () -> open(MaidMenu.Tab.BACKPACK)));
        addRenderableWidget(button("Bauble", x, y + 44, () -> open(MaidMenu.Tab.BAUBLE)));
        addRenderableWidget(button("Config", x, y + 66, () -> open(MaidMenu.Tab.CONFIG)));
        addRenderableWidget(button("Task", x, y + 88, () -> open(MaidMenu.Tab.TASK)));

        if (menu.getTab() == MaidMenu.Tab.MAIN || menu.getTab() == MaidMenu.Tab.TASK) {
            addRenderableWidget(button("Idle", x, y + 116, () -> setTask(MaidTasks.IDLE)));
            addRenderableWidget(button("Farm", x, y + 138, () -> setTask(MaidTasks.FARM)));
            addRenderableWidget(button("Attack", x, y + 160, () -> setTask(MaidTasks.ATTACK)));
        }
        if (menu.getTab() == MaidMenu.Tab.CONFIG) {
            addRenderableWidget(button("Pick type", x, y + 116, this::cyclePickType));
            addRenderableWidget(button("Show backpack", x, y + 138, this::toggleShowBackpack));
            addRenderableWidget(button("Show back item", x, y + 160, this::toggleShowBackItem));
        }
        if (menu.getTab() == MaidMenu.Tab.BACKPACK) {
            addRenderableWidget(button("Backpack tier", x, y + 116, this::cycleBackpackTier));
        }
        if (menu.getTab() == MaidMenu.Tab.TASK) {
            addRenderableWidget(button("Attack list", x, y + 188, this::openAttackList));
        }
    }

    private Button button(String text, int x, int y, Runnable action) {
        return Button.builder(Component.literal(text), ignored -> action.run()).bounds(x, y, 80, 18).build();
    }

    private MaidEntity maid() {
        return menu.getMaid();
    }

    private void open(MaidMenu.Tab tab) {
        if (maid() != null) {
            ModPayloads.sendOpenTab(maid().getId(), tab);
        }
    }

    private void setTask(ResourceLocation task) {
        if (maid() != null) {
            ModPayloads.sendSetTask(maid(), task);
        }
    }

    private void saveConfig() {
        if (maid() != null) {
            ModPayloads.sendSubConfig(maid().getId(), maid().getPickType(), maid().isShowBackpack(),
                    maid().isShowBackItem(), maid().getBackpackTier());
        }
    }

    private void cyclePickType() {
        if (maid() != null) {
            maid().setPickType((maid().getPickType() + 1) % 4);
            saveConfig();
        }
    }

    private void toggleShowBackpack() {
        if (maid() != null) {
            maid().setShowBackpack(!maid().isShowBackpack());
            saveConfig();
        }
    }

    private void toggleShowBackItem() {
        if (maid() != null) {
            maid().setShowBackItem(!maid().isShowBackItem());
            saveConfig();
        }
    }

    private void cycleBackpackTier() {
        if (maid() != null) {
            maid().setBackpackTier((maid().getBackpackTier() + 1) % 4);
            saveConfig();
        }
    }

    private void openAttackList() {
        if (maid() != null && minecraft != null && minecraft.player != null) {
            // Leave the container menu before switching to the plain attack-list screen.
            minecraft.player.closeContainer();
            minecraft.setScreen(new AttackListScreen(maid().getId()));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
