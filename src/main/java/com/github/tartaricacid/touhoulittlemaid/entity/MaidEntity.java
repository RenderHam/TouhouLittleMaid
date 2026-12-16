package com.github.tartaricacid.touhoulittlemaid.entity;

import com.github.tartaricacid.touhoulittlemaid.inventory.MaidMenu;
import com.github.tartaricacid.touhoulittlemaid.item.BaubleItem;
import com.github.tartaricacid.touhoulittlemaid.item.MaidBackpackItem;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import com.github.tartaricacid.touhoulittlemaid.registry.ModMenus;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The maid entity. Behavior is ported from the reference's EntityMaid; Forge-specific capability,
 * event-bus, brain and extension machinery is replaced with plain Fabric/vanilla equivalents.
 */
public class MaidEntity extends TamableAnimal {
    public static final EntityType<MaidEntity> TYPE = EntityType.Builder.of(MaidEntity::new, MobCategory.CREATURE)
            .sized(0.6f, 1.5f).clientTrackingRange(10).build("maid");

    private static final EntityDataAccessor<Integer> DATA_FAVORABILITY =
            SynchedEntityData.defineId(MaidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(MaidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_TASK =
            SynchedEntityData.defineId(MaidEntity.class, EntityDataSerializers.STRING);

    private static final String FAVORABILITY_TAG = "MaidFavorability";
    private static final String VARIANT_TAG = "MaidVariant";
    private static final String TASK_TAG = "MaidTask";
    private static final int VARIANT_COUNT = 4;
    private static final int TELEPORT_DISTANCE_SQR = 144;
    private static final int MAX_TELEPORT_ATTEMPTS = 10;

    private final MaidFavorability favorability;
    private final SimpleContainer inventory = new SimpleContainer(27);
    private final SimpleContainer armor = new SimpleContainer(4);
    private final SimpleContainer hands = new SimpleContainer(2);
    private final SimpleContainer backpack = new SimpleContainer(30);
    private final SimpleContainer baubles = new SimpleContainer(30);
    private final Map<ResourceLocation, MonsterType> attackList = new HashMap<>();

    private int pickType;
    private boolean showBackpack = true;
    private boolean showBackItem = true;
    private int backpackTier;

    public MaidEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.favorability = new MaidFavorability(this);
        this.setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createLivingAttributes()
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.ATTACK_KNOCKBACK)
                .add(Attributes.ATTACK_DAMAGE)
                .add(Attributes.ATTACK_SPEED);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        // Maids do not breed in the reference; taming is the only acquisition path.
        return null;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FAVORABILITY, 0);
        this.entityData.define(DATA_VARIANT, 0);
        this.entityData.define(DATA_TASK, MaidTasks.IDLE.toString());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(Items.CAKE), false));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0, 6.0F, 2.0F, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        setVariant(this.getRandom().nextInt(VARIANT_COUNT));
        favorability.applyStats(favorability.getLevel(), true);
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!isTame()) {
            if (!player.getItemInHand(hand).is(Items.CAKE)) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide) {
                if (!player.isCreative()) {
                    player.getItemInHand(hand).shrink(1);
                }
                this.tame(player);
                this.navigation.stop();
                this.setTarget(null);
                level().broadcastEntityEvent(this, (byte) 7);
                this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isOwnedBy(player)) {
            ItemStack held = player.getItemInHand(hand);
            // Right-click with a backpack item equips it; a different tier swaps and refunds the old item.
            if (held.getItem() instanceof MaidBackpackItem backpack && backpack.getTier() != getBackpackTier()) {
                if (!level().isClientSide) {
                    equipBackpack(player, backpack, held);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            // Shears take the backpack off (reference: HandleBackpackEvent).
            if (held.is(Items.SHEARS) && getBackpackTier() > 0) {
                if (!level().isClientSide) {
                    takeOffBackpack(player, held);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) {
                if (player.isShiftKeyDown()) {
                    boolean sit = !isOrderedToSit();
                    setOrderedToSit(sit);
                    setInSittingPose(sit);
                } else {
                    openGui(player, MaidMenu.Tab.MAIN);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** Equips the held backpack, refunding the previously equipped tier item to the player. */
    private void equipBackpack(Player player, MaidBackpackItem backpack, ItemStack held) {
        int previous = getBackpackTier();
        if (previous > 0) {
            giveOrDrop(player, new ItemStack(backpackForTier(previous)));
        }
        setBackpackTier(backpack.getTier());
        if (!player.isCreative()) {
            held.shrink(1);
        }
        playSound(SoundEvents.HORSE_SADDLE, 0.5F, 1.0F);
    }

    /** Removes the backpack with shears, returning it to the player and wearing the shears by 1. */
    private void takeOffBackpack(Player player, ItemStack shears) {
        int tier = getBackpackTier();
        setBackpackTier(0);
        // Contents stay in the maid's backpack container; only the tier item is refunded (MVP simplification).
        giveOrDrop(player, new ItemStack(backpackForTier(tier)));
        shears.hurtAndBreak(1, player, item -> player.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        player.getCooldowns().addCooldown(shears.getItem(), 20);
        playSound(SoundEvents.HORSE_SADDLE, 0.5F, 1.0F);
    }

    private static MaidBackpackItem backpackForTier(int tier) {
        return switch (tier) {
            case 1 -> ModItems.MAID_BACKPACK_SMALL;
            case 2 -> ModItems.MAID_BACKPACK_MIDDLE;
            default -> ModItems.MAID_BACKPACK_BIG;
        };
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Opens one of the maid GUI tabs; the tab and entity id are sent as screen-opening data. */
    public void openGui(Player player, MaidMenu.Tab tab) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }
        serverPlayer.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(net.minecraft.server.level.ServerPlayer player,
                                               net.minecraft.network.FriendlyByteBuf buf) {
                buf.writeInt(getId());
                buf.writeByte(tab.ordinal());
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("entity.touhou_little_maid.maid");
            }

            @Override
            public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory,
                                                    Player player) {
                return new MaidMenu(ModMenus.typeFor(tab), syncId, inventory, getId(), tab);
            }
        });
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Reference behavior: owner/allied damage is reduced to a fifth, capped at 2.
        if (source.getEntity() instanceof Player player && this.isAlliedTo(player)) {
            amount = Mth.clamp(amount / 5.0F, 0.0F, 2.0F);
        }
        // Protect baubles cancel the hit entirely and wear out by 1 (reference: IMaidBauble#onInjured).
        if (!level().isClientSide && blockWithBauble(source)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Returns true when a matching protect bauble absorbed this damage instance. */
    private boolean blockWithBauble(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FALL)) {
            return wearBauble(ModItems.FALL_PROTECT_BAUBLE, null);
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return wearBauble(ModItems.FIRE_PROTECT_BAUBLE, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300));
        }
        return false;
    }

    /** Damages the first matching bauble stack by 1; returns false when none is equipped. */
    private boolean wearBauble(BaubleItem bauble, @Nullable MobEffectInstance bonusEffect) {
        for (int i = 0; i < baubles.getContainerSize(); i++) {
            ItemStack stack = baubles.getItem(i);
            if (stack.is(bauble)) {
                stack.hurtAndBreak(1, this, item -> this.broadcastBreakEvent(EquipmentSlot.CHEST));
                if (bonusEffect != null) {
                    addEffect(bonusEffect);
                }
                return true;
            }
        }
        return false;
    }

    /** True when any bauble slot holds the given bauble (used by the pickup range extension). */
    private boolean hasBauble(BaubleItem bauble) {
        for (int i = 0; i < baubles.getContainerSize(); i++) {
            if (baubles.getItem(i).is(bauble)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void die(DamageSource cause) {
        favorability.onDeath();
        super.die(cause);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        favorability.tick();
        if (this.tickCount % 40 == 0 && isTame()) {
            Player owner = this.getOwner() instanceof Player player ? player : null;
            if (owner != null && owner.level() == level()
                    && this.distanceToSqr(owner) > TELEPORT_DISTANCE_SQR) {
                teleportToOwner(owner);
            }
        }
        if (isTame()) {
            updateTask();
            if (this.tickCount % 20 == 0) {
                pickupTick();
            }
        }
    }

    private void updateTask() {
        ResourceLocation task = getTask();
        if (MaidTasks.FARM.equals(task)) {
            setTarget(null);
            if (this.tickCount % 20 == 0) {
                farmTick();
            }
        } else if (MaidTasks.ATTACK.equals(task)) {
            if (this.tickCount % 10 == 0) {
                attackTick();
            }
        } else {
            setTarget(null);
        }
    }

    /** Faithful farm behavior: harvest mature crops, plant seeds on farmland, never till. */
    private void farmTick() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos center = blockPosition();
        int radius = 6;
        BlockPos crop = null;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius),
                center.offset(radius, 1, radius))) {
            BlockState state = level().getBlockState(pos);
            if (state.getBlock() instanceof CropBlock cropBlock && cropBlock.isMaxAge(state)) {
                crop = pos.immutable();
                break;
            }
        }
        if (crop != null) {
            if (distanceToSqr(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5) > 4.0) {
                getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.0);
            } else {
                getNavigation().stop();
                harvest(crop, level().getBlockState(crop), serverLevel);
            }
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius),
                center.offset(radius, 1, radius))) {
            if (level().getBlockState(pos).getBlock() instanceof FarmBlock
                    && level().getBlockState(pos.above()).is(Blocks.AIR)) {
                ItemStack seed = findSeed();
                if (seed != null) {
                    level().setBlockAndUpdate(pos.above(), ((BlockItem) seed.getItem()).getBlock().defaultBlockState());
                    seed.shrink(1);
                    break;
                }
            }
        }
    }

    private void harvest(BlockPos pos, BlockState state, ServerLevel serverLevel) {
        if (getMainHandItem().getItem() instanceof HoeItem) {
            level().destroyBlock(pos, true);
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, serverLevel, pos,
                state.hasBlockEntity() ? level().getBlockEntity(pos) : null, this, getMainHandItem());
        for (ItemStack drop : drops) {
            ItemStack remaining = inventory.addItem(drop.copy());
            if (!remaining.isEmpty()) {
                Block.popResource(serverLevel, pos, remaining);
            }
        }
        if (state.getBlock() instanceof CropBlock && state.hasProperty(CropBlock.AGE)) {
            level().setBlockAndUpdate(pos, state.setValue(CropBlock.AGE, 0));
        } else {
            level().destroyBlock(pos, false);
        }
    }

    private ItemStack findSeed() {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof CropBlock
                    && stack.getCount() > 0) {
                return stack;
            }
        }
        return null;
    }

    /** Melee attack task: pick a filtered target; MeleeAttackGoal performs the chase and hit. */
    private void attackTick() {
        boolean armed = getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND)
                .containsKey(Attributes.ATTACK_DAMAGE);
        if (!armed) {
            setTarget(null);
            return;
        }
        LivingEntity best = null;
        double bestDistance = 100.0;
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class,
                new AABB(blockPosition()).inflate(10, 4, 10))) {
            if (entity == this || !canAttackTarget(entity)) {
                continue;
            }
            double distance = distanceToSqr(entity);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        setTarget(best);
    }

    public boolean canAttackTarget(LivingEntity target) {
        if (target instanceof Player || target instanceof ArmorStand || target == this) {
            return false;
        }
        if (target instanceof TamableAnimal tamable && tamable.getOwnerUUID() != null) {
            return false;
        }
        if (target.getCustomName() != null && target.getCustomName().getString().startsWith("MaidNoAttack")) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        MonsterType type = attackList.getOrDefault(id, defaultMonsterType(target));
        if (type == MonsterType.FRIENDLY) {
            return false;
        }
        if (type == MonsterType.HOSTILE) {
            return true;
        }
        Player owner = getOwner() instanceof Player player ? player : null;
        return (owner != null && (target.equals(owner.getLastHurtByMob()) || target.equals(owner.getLastHurtMob())))
                || target.equals(getLastHurtByMob());
    }

    private MonsterType defaultMonsterType(LivingEntity target) {
        if (target instanceof Enemy) {
            return MonsterType.HOSTILE;
        }
        if (target instanceof TamableAnimal || target instanceof Npc) {
            return MonsterType.FRIENDLY;
        }
        return MonsterType.NEUTRAL;
    }

    /** Magnet pickup, gated by the config-tab PickType setting; a full inventory leaves items on the ground. */
    private void pickupTick() {
        if (pickType <= 0) {
            return;
        }
        double range = pickType * 2.0;
        // The item magnet bauble greatly extends the pickup range (reference: ItemMagnetBauble).
        if (hasBauble(ModItems.ITEM_MAGNET_BAUBLE)) {
            range += 4.0;
        }
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class,
                new AABB(blockPosition()).inflate(range, 2, range))) {
            ItemStack remaining = inventory.addItem(item.getItem().copy());
            if (remaining.isEmpty()) {
                item.discard();
            } else {
                item.setItem(remaining);
            }
        }
    }

    /** Ten tried positions around the owner, never within 2 blocks of them, matching the reference. */
    private boolean teleportToOwner(Player owner) {
        net.minecraft.core.BlockPos ownerPos = owner.blockPosition();
        for (int i = 0; i < MAX_TELEPORT_ATTEMPTS; ++i) {
            int x = ownerPos.getX() + this.getRandom().nextInt(7) - 3;
            int y = ownerPos.getY() + this.getRandom().nextInt(3) - 1;
            int z = ownerPos.getZ() + this.getRandom().nextInt(7) - 3;
            if (Math.abs(x - owner.getX()) < 2 && Math.abs(z - owner.getZ()) < 2) {
                continue;
            }
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
            BlockPathTypes pathType = WalkNodeEvaluator.getBlockPathTypeStatic(level(), pos.mutable());
            if (pathType != BlockPathTypes.WALKABLE && pathType != BlockPathTypes.WATER) {
                continue;
            }
            if (level().getBlockState(pos).is(Blocks.AIR)
                    && level().noCollision(this, this.getBoundingBox().move(
                    pos.getX() - this.blockPosition().getX(),
                    pos.getY() - this.blockPosition().getY(),
                    pos.getZ() - this.blockPosition().getZ()))) {
                this.moveTo(x + 0.5, y, z + 0.5, this.getYRot(), this.getXRot());
                this.getNavigation().stop();
                return true;
            }
        }
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(FAVORABILITY_TAG, getFavorability());
        tag.putInt(VARIANT_TAG, getVariant());
        tag.putString(TASK_TAG, getTask().toString());
        tag.putInt("MaidPickType", pickType);
        tag.putBoolean("MaidShowBackpack", showBackpack);
        tag.putBoolean("MaidShowBackItem", showBackItem);
        tag.putInt("MaidBackpackTier", backpackTier);
        favorability.save(tag);
        saveContainer(tag, "MaidInventory", inventory);
        saveContainer(tag, "MaidArmor", armor);
        saveContainer(tag, "MaidHands", hands);
        saveContainer(tag, "MaidBackpack", backpack);
        saveContainer(tag, "MaidBaubles", baubles);
        CompoundTag list = new CompoundTag();
        attackList.forEach((id, type) -> list.putString(id.toString(), type.name()));
        tag.put("MaidAttackList", list);
    }

    private static void saveContainer(CompoundTag tag, String key, SimpleContainer container) {
        tag.put(key, ContainerHelper.saveAllItems(new CompoundTag(), container.items));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFavorability(tag.getInt(FAVORABILITY_TAG));
        setVariant(tag.getInt(VARIANT_TAG));
        setTask(ResourceLocation.tryParse(tag.getString(TASK_TAG)));
        pickType = tag.getInt("MaidPickType");
        showBackpack = tag.getBoolean("MaidShowBackpack");
        showBackItem = tag.getBoolean("MaidShowBackItem");
        backpackTier = tag.getInt("MaidBackpackTier");
        favorability.load(tag);
        loadContainer(tag, "MaidInventory", inventory);
        loadContainer(tag, "MaidArmor", armor);
        loadContainer(tag, "MaidHands", hands);
        loadContainer(tag, "MaidBackpack", backpack);
        loadContainer(tag, "MaidBaubles", baubles);
        attackList.clear();
        CompoundTag list = tag.getCompound("MaidAttackList");
        for (String key : list.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            try {
                MonsterType type = MonsterType.valueOf(list.getString(key));
                if (id != null) {
                    attackList.put(id, type);
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore unknown policies from older data.
            }
        }
        if (!level().isClientSide) {
            favorability.applyStats(favorability.getLevel(), false);
        }
    }

    private static void loadContainer(CompoundTag tag, String key, SimpleContainer container) {
        ContainerHelper.loadAllItems(tag.getCompound(key), container.items);
    }

    public int getFavorability() {
        return this.entityData.get(DATA_FAVORABILITY);
    }

    public void setFavorability(int value) {
        this.entityData.set(DATA_FAVORABILITY, Mth.clamp(value, 0, MaidFavorability.MAX_POINT));
    }

    public MaidFavorability getFavorabilityManager() {
        return favorability;
    }

    public int getVariant() {
        return Mth.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANT_COUNT - 1);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, Mth.clamp(variant, 0, VARIANT_COUNT - 1));
    }

    public ResourceLocation getTask() {
        ResourceLocation task = ResourceLocation.tryParse(this.entityData.get(DATA_TASK));
        return task != null && MaidTasks.isValid(task) ? task : MaidTasks.IDLE;
    }

    public void setTask(@Nullable ResourceLocation task) {
        this.entityData.set(DATA_TASK, task != null && MaidTasks.isValid(task) ? task.toString() : MaidTasks.IDLE.toString());
    }

    public SimpleContainer getInventory() {
        return inventory;
    }

    public SimpleContainer getArmor() {
        return armor;
    }

    public SimpleContainer getHands() {
        return hands;
    }

    public SimpleContainer getBackpack() {
        return backpack;
    }

    public SimpleContainer getBaubles() {
        return baubles;
    }

    public int getPickType() {
        return pickType;
    }

    public void setPickType(int value) {
        this.pickType = Mth.clamp(value, 0, 3);
    }

    public boolean isShowBackpack() {
        return showBackpack;
    }

    public void setShowBackpack(boolean value) {
        this.showBackpack = value;
    }

    public boolean isShowBackItem() {
        return showBackItem;
    }

    public void setShowBackItem(boolean value) {
        this.showBackItem = value;
    }

    public int getBackpackTier() {
        return backpackTier;
    }

    public void setBackpackTier(int tier) {
        this.backpackTier = Mth.clamp(tier, 0, 3);
    }

    public Map<ResourceLocation, MonsterType> getAttackList() {
        return attackList;
    }

    public void setAttackList(Map<ResourceLocation, MonsterType> list) {
        attackList.clear();
        attackList.putAll(list);
    }
}
