package com.github.tartaricacid.touhoulittlemaid.registry;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.MaidMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

/** Maid GUI menu types. One handler serves all tabs; the tab is carried in the opening buffer. */
public final class ModMenus {
    private ModMenus() {
    }

    public static final MenuType<MaidMenu> MAIN = type(MaidMenu.Tab.MAIN);
    public static final MenuType<MaidMenu> BACKPACK = type(MaidMenu.Tab.BACKPACK);
    public static final MenuType<MaidMenu> BAUBLE = type(MaidMenu.Tab.BAUBLE);
    public static final MenuType<MaidMenu> CONFIG = type(MaidMenu.Tab.CONFIG);
    public static final MenuType<MaidMenu> TASK = type(MaidMenu.Tab.TASK);
    public static final MenuType<MaidMenu> ATTACK_LIST = type(MaidMenu.Tab.ATTACK_LIST);

    private static MenuType<MaidMenu> type(MaidMenu.Tab tab) {
        return new ExtendedScreenHandlerType<>((syncId, inventory, buf) ->
                new MaidMenu(typeFor(tab), syncId, inventory, buf));
    }

    public static MenuType<MaidMenu> typeFor(MaidMenu.Tab tab) {
        return switch (tab) {
            case MAIN -> MAIN;
            case BACKPACK -> BACKPACK;
            case BAUBLE -> BAUBLE;
            case CONFIG -> CONFIG;
            case TASK -> TASK;
            case ATTACK_LIST -> ATTACK_LIST;
        };
    }

    public static void register() {
        register("maid_main", MAIN);
        register("maid_backpack", BACKPACK);
        register("maid_bauble", BAUBLE);
        register("maid_config", CONFIG);
        register("maid_task", TASK);
        register("maid_attack_list", ATTACK_LIST);
    }

    private static void register(String path, MenuType<MaidMenu> type) {
        Registry.register(BuiltInRegistries.MENU, TouhouLittleMaid.id(path), type);
    }
}
