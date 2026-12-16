package com.github.tartaricacid.touhoulittlemaid.entity;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** The three MVP tasks. UIDs match the reference so behavior is recognizable. */
public final class MaidTasks {
    private MaidTasks() {
    }

    public static final ResourceLocation IDLE = id("idle");
    public static final ResourceLocation FARM = id("farm");
    public static final ResourceLocation ATTACK = id("attack");
    public static final List<ResourceLocation> ALL = List.of(IDLE, FARM, ATTACK);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(TouhouLittleMaid.MOD_ID, path);
    }

    public static Item icon(ResourceLocation task) {
        if (FARM.equals(task)) {
            return Items.IRON_HOE;
        }
        if (ATTACK.equals(task)) {
            return Items.DIAMOND_SWORD;
        }
        return Items.FEATHER;
    }

    public static boolean isValid(ResourceLocation task) {
        return ALL.contains(task);
    }
}
