package com.github.tartaricacid.touhoulittlemaid.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import org.jetbrains.annotations.Nullable;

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

    private static final String FAVORABILITY_TAG = "MaidFavorability";
    private static final String VARIANT_TAG = "MaidVariant";
    private static final int VARIANT_COUNT = 4;
    private static final int TELEPORT_DISTANCE_SQR = 144;
    private static final int MAX_TELEPORT_ATTEMPTS = 10;

    private final MaidFavorability favorability;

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
    public net.minecraft.world.entity.AgeableMob getBreedOffspring(ServerLevel level, net.minecraft.world.entity.AgeableMob other) {
        // Maids do not breed in the reference; taming is the only acquisition path.
        return null;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FAVORABILITY, 0);
        this.entityData.define(DATA_VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.0, Ingredient.of(Items.CAKE), false));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0, 6.0F, 2.0F, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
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
            if (!level().isClientSide) {
                boolean sit = !isOrderedToSit();
                setOrderedToSit(sit);
                setInSittingPose(sit);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Reference behavior: owner/allied damage is reduced to a fifth, capped at 2.
        if (source.getEntity() instanceof Player player && this.isAlliedTo(player)) {
            amount = Mth.clamp(amount / 5.0F, 0.0F, 2.0F);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource cause) {
        favorability.onDeath();
        super.die(cause);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && this.tickCount % 40 == 0 && isTame()) {
            Player owner = this.getOwner() instanceof Player player ? player : null;
            if (owner != null && owner.level() == level()
                    && this.distanceToSqr(owner) > TELEPORT_DISTANCE_SQR) {
                teleportToOwner(owner);
            }
        }
        if (!level().isClientSide) {
            favorability.tick();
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
        favorability.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFavorability(tag.getInt(FAVORABILITY_TAG));
        setVariant(tag.getInt(VARIANT_TAG));
        favorability.load(tag);
        if (!level().isClientSide) {
            favorability.applyStats(favorability.getLevel(), false);
        }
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
}
