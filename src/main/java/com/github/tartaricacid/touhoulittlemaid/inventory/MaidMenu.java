package com.github.tartaricacid.touhoulittlemaid.inventory;

import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.github.tartaricacid.touhoulittlemaid.item.BaubleItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One container menu for every maid tab; the tab controls which inventories get slots. */
public class MaidMenu extends AbstractContainerMenu {
    public enum Tab {MAIN, BACKPACK, BAUBLE, CONFIG, TASK, ATTACK_LIST}

    private final MaidEntity maid;
    private final int entityId;
    private final Tab tab;

    public MaidMenu(MenuType<?> type, int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(type, syncId, playerInventory, buf.readInt(), Tab.values()[buf.readByte()]);
    }

    public MaidMenu(MenuType<?> type, int syncId, Inventory playerInventory, int entityId, Tab tab) {
        super(type, syncId);
        this.entityId = entityId;
        this.tab = tab;
        this.maid = playerInventory.player.level().getEntity(entityId) instanceof MaidEntity m ? m : null;

        int y = 18;
        if (tab == Tab.MAIN || tab == Tab.BAUBLE) {
            addGrid(maid != null ? maid.getInventory() : new SimpleContainer(27), 9, 3, 8, y);
            addArmorAndHands(y);
        }
        if (tab == Tab.BACKPACK) {
            int size = switch (maid != null ? maid.getBackpackTier() : 0) {
                case 1 -> 6;
                case 2 -> 18;
                case 3 -> 30;
                default -> 0;
            };
            if (size > 0) {
                addGrid(maid.getBackpack(), size, 9, 8, y);
            }
        }
        if (tab == Tab.BAUBLE) {
            for (int i = 0; i < 30; i++) {
                int row = i / 6;
                addSlot(new Slot(maid != null ? maid.getBaubles() : new SimpleContainer(30), i,
                        8 + (i % 6) * 18, y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return maid != null && stack.getItem() instanceof BaubleItem
                                && maid.getFavorabilityManager().getLevel() >= row;
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return maid != null && maid.getFavorabilityManager().getLevel() >= row;
                    }
                });
            }
        }
        // Player inventory: 27 main slots + 9 hotbar slots.
        addGrid(playerInventory, 9, 3, 8, 104, 27);
        addGrid(playerInventory, 9, 1, 8, 162, 9);
    }

    private void addArmorAndHands(int y) {
        if (maid == null) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            int index = i;
            addSlot(new Slot(maid.getArmor(), index, 200, y + index * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    EquipmentSlot slot = switch (index) {
                        case 0 -> EquipmentSlot.HEAD;
                        case 1 -> EquipmentSlot.CHEST;
                        case 2 -> EquipmentSlot.LEGS;
                        default -> EquipmentSlot.FEET;
                    };
                    return net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(stack) == slot
                            && stack.getItem() != Items.AIR;
                }
            });
        }
        for (int i = 0; i < 2; i++) {
            addSlot(new Slot(maid.getHands(), i, 200, y + 80 + i * 18));
        }
    }

    private void addGrid(Container container, int columns, int rows, int x0, int y0) {
        addGrid(container, columns, rows, x0, y0, columns * rows);
    }

    private void addGrid(Container container, int columns, int rows, int x0, int y0, int size) {
        for (int i = 0; i < size; i++) {
            addSlot(new Slot(container, i, x0 + (i % columns) * 18, y0 + (i / columns) * 18));
        }
    }

    public MaidEntity getMaid() {
        return maid;
    }

    public Tab getTab() {
        return tab;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack item = slot.getItem();
            stack = item.copy();
            int playerStart = tab == Tab.MAIN || tab == Tab.BAUBLE ? 33 : 0;
            if (index < playerStart) {
                if (!moveItemStackTo(item, playerStart, slots.size(), false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(item, 0, playerStart, false)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(item, stack);
            if (item.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return stack;
    }

    @Override
    public boolean stillValid(Player player) {
        return maid != null && !maid.isRemoved() && maid.isAlive() && maid.distanceTo(player) < 8.0F;
    }
}
