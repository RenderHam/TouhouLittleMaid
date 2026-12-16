package com.github.tartaricacid.touhoulittlemaid.network;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.github.tartaricacid.touhoulittlemaid.entity.MonsterType;
import com.github.tartaricacid.touhoulittlemaid.inventory.MaidMenu;
import com.github.tartaricacid.touhoulittlemaid.registry.ModMenus;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/** Legacy channel payloads for the maid GUI (Fabric API 0.92 uses channels, not PayloadTypeRegistry). */
public final class ModPayloads {
    private ModPayloads() {
    }

    public static final ResourceLocation SET_TASK = id("set_task");
    public static final ResourceLocation SET_SUBCONFIG = id("set_subconfig");
    public static final ResourceLocation SET_ATTACK_LIST = id("set_attack_list");
    public static final ResourceLocation OPEN_TAB = id("open_tab");
    public static final ResourceLocation ATTACK_LIST = id("attack_list");

    private static ResourceLocation id(String path) {
        return new ResourceLocation(TouhouLittleMaid.MOD_ID, path);
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SET_TASK, (server, player, handler, buf, sender) -> {
            int entityId = buf.readInt();
            ResourceLocation task = buf.readResourceLocation();
            server.execute(() -> maid(player, entityId).ifPresent(maid -> maid.setTask(task)));
        });
        ServerPlayNetworking.registerGlobalReceiver(SET_SUBCONFIG, (server, player, handler, buf, sender) -> {
            int entityId = buf.readInt();
            int pickType = buf.readVarInt();
            boolean showBackpack = buf.readBoolean();
            boolean showBackItem = buf.readBoolean();
            int backpackTier = buf.readVarInt();
            server.execute(() -> maid(player, entityId).ifPresent(maid -> {
                maid.setPickType(pickType);
                maid.setShowBackpack(showBackpack);
                maid.setShowBackItem(showBackItem);
                maid.setBackpackTier(backpackTier);
            }));
        });
        ServerPlayNetworking.registerGlobalReceiver(SET_ATTACK_LIST, (server, player, handler, buf, sender) -> {
            int entityId = buf.readInt();
            Map<ResourceLocation, MonsterType> list = readAttackList(buf);
            server.execute(() -> maid(player, entityId).ifPresent(maid -> maid.setAttackList(list)));
        });
        ServerPlayNetworking.registerGlobalReceiver(OPEN_TAB, (server, player, handler, buf, sender) -> {
            int entityId = buf.readInt();
            MaidMenu.Tab tab = MaidMenu.Tab.values()[buf.readByte()];
            server.execute(() -> maid(player, entityId).ifPresent(maid -> {
                // Send the attack list first so the screen has fresh data when it opens.
                if (tab == MaidMenu.Tab.ATTACK_LIST || tab == MaidMenu.Tab.TASK) {
                    sendAttackList(player, maid);
                }
                maid.openGui(player, tab);
            }));
        });
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(ATTACK_LIST,
                (client, handler, buf, sender) -> client.execute(() ->
                        com.github.tartaricacid.touhoulittlemaid.client.AttackListScreen.LAST_RECEIVED = readAttackList(buf)));
    }

    public static Map<ResourceLocation, MonsterType> readAttackList(FriendlyByteBuf buf) {
        Map<ResourceLocation, MonsterType> map = new HashMap<>();
        int size = buf.readVarInt();
        for (int i = 0; i < size; i++) {
            map.put(buf.readResourceLocation(), MonsterType.values()[buf.readByte()]);
        }
        return map;
    }

    public static void writeAttackList(FriendlyByteBuf buf, Map<ResourceLocation, MonsterType> map) {
        buf.writeVarInt(map.size());
        map.forEach((id, type) -> {
            buf.writeResourceLocation(id);
            buf.writeByte(type.ordinal());
        });
    }

    private static java.util.Optional<MaidEntity> maid(Player player, int entityId) {
        Entity entity = player.level().getEntity(entityId);
        if (entity instanceof MaidEntity maid && maid.isOwnedBy(player)) {
            return java.util.Optional.of(maid);
        }
        return java.util.Optional.empty();
    }

    private static void sendAttackList(ServerPlayer player, MaidEntity maid) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        writeAttackList(buf, maid.getAttackList());
        ServerPlayNetworking.send(player, ATTACK_LIST, buf);
    }

    // Client -> server helpers.

    public static void sendSetTask(MaidEntity maid, ResourceLocation task) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeInt(maid.getId());
        buf.writeResourceLocation(task);
        ClientPlayNetworking.send(SET_TASK, buf);
    }

    public static void sendOpenTab(int entityId, MaidMenu.Tab tab) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeInt(entityId);
        buf.writeByte(tab.ordinal());
        ClientPlayNetworking.send(OPEN_TAB, buf);
    }

    public static void sendSubConfig(int entityId, int pickType, boolean showBackpack, boolean showBackItem,
                                     int backpackTier) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeInt(entityId);
        buf.writeVarInt(pickType);
        buf.writeBoolean(showBackpack);
        buf.writeBoolean(showBackItem);
        buf.writeVarInt(backpackTier);
        ClientPlayNetworking.send(SET_SUBCONFIG, buf);
    }

    public static void sendAttackList(int entityId, Map<ResourceLocation, MonsterType> list) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeInt(entityId);
        writeAttackList(buf, list);
        ClientPlayNetworking.send(SET_ATTACK_LIST, buf);
    }
}
