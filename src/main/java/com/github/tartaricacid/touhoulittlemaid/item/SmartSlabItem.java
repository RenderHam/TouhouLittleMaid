package com.github.tartaricacid.touhoulittlemaid.item;

import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Three smart slab states ported from the reference's ItemSmartSlab: INIT spawns a tame maid,
 * EMPTY captures one, HAS_MAID places a stored one back. Storage is plain item NBT.
 */
public class SmartSlabItem extends Item {
    public enum Type {INIT, EMPTY, HAS_MAID}

    private static final String MAID_INFO = "MaidInfo";
    private static final String MAID_OWNER = "MaidOwner";
    private static final String INIT_MAID_OWNER = "InitMaidOwner";

    private final Type type;

    public SmartSlabItem(Type type) {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
        this.type = type;
    }

    @Override
    public String getDescriptionId() {
        return "item.touhou_little_maid.smart_slab";
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return type != Type.EMPTY;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() != Direction.UP || type == Type.EMPTY) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().above();
        if (!level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.AIR)) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        if (type == Type.INIT) {
            UUID locked = stack.getTag() == null || !stack.getTag().hasUUID(INIT_MAID_OWNER)
                    ? net.minecraft.Util.NIL_UUID : stack.getTag().getUUID(INIT_MAID_OWNER);
            if (!locked.equals(net.minecraft.Util.NIL_UUID) && !locked.equals(player.getUUID())) {
                if (!level.isClientSide) {
                    player.sendSystemMessage(Component.translatable("tooltips.touhou_little_maid.smart_slab.not_your_maid")
                            .withStyle(ChatFormatting.DARK_RED));
                }
                return InteractionResult.FAIL;
            }
        }
        CompoundTag stored = type == Type.HAS_MAID ? stack.getTagElement(MAID_INFO) : null;
        if (type == Type.HAS_MAID && (stored == null
                || !player.getUUID().equals(stored.getUUID(MAID_OWNER)))) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        MaidEntity maid = new MaidEntity(MaidEntity.TYPE, level);
        if (stored != null) {
            maid.load(stored);
        } else {
            maid.tame(player);
        }
        maid.finalizeSpawn((net.minecraft.server.level.ServerLevel) level,
                level.getCurrentDifficultyAt(pos), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, null, null);
        maid.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(maid);
        maid.playSound(SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F + level.random.nextFloat() * 0.1F);
        player.setItemInHand(context.getHand(), ModItems.SMART_SLAB_EMPTY.getDefaultInstance());
        player.getCooldowns().addCooldown(ModItems.SMART_SLAB_EMPTY, 20);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (type != Type.EMPTY || !(entity instanceof MaidEntity maid) || !maid.isTame()
                || !maid.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.FAIL;
        }
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        CompoundTag data = new CompoundTag();
        maid.saveWithoutId(data);
        data.putUUID(MAID_OWNER, player.getUUID());
        ItemStack result = ModItems.SMART_SLAB_HAS_MAID.getDefaultInstance();
        result.getOrCreateTag().put(MAID_INFO, data);
        player.setItemInHand(hand, result);
        player.getCooldowns().addCooldown(ModItems.SMART_SLAB_HAS_MAID, 20);
        maid.playSound(SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F + player.level().random.nextFloat() * 0.1F);
        maid.discard();
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltips.touhou_little_maid.smart_slab.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
