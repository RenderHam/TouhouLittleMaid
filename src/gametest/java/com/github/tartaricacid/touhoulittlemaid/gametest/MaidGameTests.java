package com.github.tartaricacid.touhoulittlemaid.gametest;

import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.github.tartaricacid.touhoulittlemaid.entity.MaidTasks;
import com.github.tartaricacid.touhoulittlemaid.inventory.MaidMenu;
import com.github.tartaricacid.touhoulittlemaid.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * GameTests for the behaviors the manual runClient checklists could not verify:
 * taming, GUI access control, sit toggle, backpack/bauble items, magnet pickup,
 * attack targeting, and the owner teleport.
 *
 * <p>Tests share one level and run concurrently within a batch, so each test pins its
 * maids ({@code spawnWithNoFreeWill} + {@code setNoAi}), disables natural mob spawns,
 * and discards its own entities before asserting.
 */
public class MaidGameTests {
    private static final Logger LOGGER = LoggerFactory.getLogger(MaidGameTests.class);

    /**
     * Logs the test-world geometry (used to design position-dependent tests) and proves
     * that an in-level mock server player resolves through {@code getOwner()}.
     */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void probeEnvironment(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int surfaceY = helper.getHeight(Heightmap.Types.WORLD_SURFACE, 0, 0);
        LOGGER.info("[gametest probe] origin={}, blockAtOrigin={}, blockBelowOrigin={}, surfaceYAtOriginColumn={}",
                origin, level.getBlockState(origin), level.getBlockState(origin.below()), surfaceY);
        BlockPos outside = helper.absolutePos(new BlockPos(4, 0, 20));
        LOGGER.info("[gametest probe] minBuildHeight={}, outsideColumn(y=-2..2)={}, directLevelHeightAtOrigin={}",
                level.getMinBuildHeight(),
                new Object[]{level.getBlockState(outside.below(2)), level.getBlockState(outside.below()),
                        level.getBlockState(outside), level.getBlockState(outside.above()), level.getBlockState(outside.above(2))},
                level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX(), origin.getZ()));

        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        maid.tame(owner);
        boolean resolved = maid.getOwner() == owner;
        LOGGER.info("[gametest probe] getOwnerResolved={}, ownerPos={}", resolved, owner.blockPosition());

        maid.discard();
        removePlayer(helper, owner);
        helper.assertTrue(resolved, "getOwner must resolve an in-level mock server player");
        helper.succeed();
    }

    /** Taming with cake: converts the maid, records the owner, consumes the cake. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void cakeTaming(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CAKE));

        InteractionResult result = maid.interact(player, InteractionHand.MAIN_HAND);
        boolean tamed = maid.isTame();
        boolean ownerMatches = Objects.equals(maid.getOwnerUUID(), player.getUUID());
        boolean cakeConsumed = player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();

        maid.discard();
        helper.assertTrue(tamed, "cake must tame the maid");
        helper.assertTrue(ownerMatches, "taming must record the player as owner");
        helper.assertTrue(cakeConsumed, "cake must be consumed");
        helper.assertTrue(result == InteractionResult.CONSUME, "server-side tame must return CONSUME");
        helper.succeed();
    }

    /** The owner's click opens the maid GUI; a non-owner's click passes through untouched. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void ownerGuiAndNonOwnerDenied(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        standOnFloor(helper, owner);
        maid.tame(owner);

        Player stranger = helper.makeMockPlayer();
        InteractionResult denied = maid.interact(stranger, InteractionHand.MAIN_HAND);
        boolean guiBlocked = !(owner.containerMenu instanceof MaidMenu);

        InteractionResult opened = maid.interact(owner, InteractionHand.MAIN_HAND);
        boolean guiOpen = owner.containerMenu instanceof MaidMenu;

        maid.discard();
        removePlayer(helper, owner);
        helper.assertTrue(denied == InteractionResult.PASS, "non-owner interaction must pass through");
        helper.assertTrue(guiBlocked, "non-owner click must not open the maid GUI");
        helper.assertTrue(opened == InteractionResult.CONSUME, "owner click must be consumed");
        helper.assertTrue(guiOpen, "owner click must open the maid GUI menu");
        helper.succeed();
    }

    /** Shift-clicking as the owner toggles the sitting pose both ways. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void sitToggle(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        standOnFloor(helper, owner);
        maid.tame(owner);

        owner.setShiftKeyDown(true);
        maid.interact(owner, InteractionHand.MAIN_HAND);
        boolean sat = maid.isOrderedToSit() && maid.isInSittingPose();

        // A second shift-click toggles back; a plain click would open the GUI instead.
        maid.interact(owner, InteractionHand.MAIN_HAND);
        boolean stood = !maid.isOrderedToSit() && !maid.isInSittingPose();
        owner.setShiftKeyDown(false);

        maid.discard();
        removePlayer(helper, owner);
        helper.assertTrue(sat, "shift-click must order the maid to sit");
        helper.assertTrue(stood, "second shift-click must stand the maid up");
        helper.succeed();
    }

    /** Equip a backpack, swap tiers (refund), then take it off with shears (refund + wear). */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void backpackLifecycle(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        // isOwnedBy resolves the owner through the level's player list, so the owner must
        // be an in-level server player; instabuild must be off or vanilla skips shears wear.
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        owner.getAbilities().instabuild = false;
        standOnFloor(helper, owner);
        maid.tame(owner);

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MAID_BACKPACK_SMALL));
        maid.interact(owner, InteractionHand.MAIN_HAND);
        int afterEquip = maid.getBackpackTier();

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MAID_BACKPACK_BIG));
        maid.interact(owner, InteractionHand.MAIN_HAND);
        int afterSwap = maid.getBackpackTier();
        long smallRefunds = countItem(owner, ModItems.MAID_BACKPACK_SMALL);

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        maid.interact(owner, InteractionHand.MAIN_HAND);
        int afterTakeoff = maid.getBackpackTier();
        long bigRefunds = countItem(owner, ModItems.MAID_BACKPACK_BIG);
        int shearsDamage = owner.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue();

        maid.discard();
        removePlayer(helper, owner);
        helper.assertTrue(afterEquip == 1, "small backpack must equip as tier 1");
        helper.assertTrue(afterSwap == 3, "big backpack must swap in as tier 3");
        helper.assertTrue(smallRefunds == 1, "swapping tiers must refund the previous backpack item");
        helper.assertTrue(afterTakeoff == 0, "shears must take the backpack off");
        helper.assertTrue(bigRefunds == 1, "takeoff must return the backpack item");
        helper.assertTrue(shearsDamage == 1, "shears must wear by 1");
        helper.succeed();
    }

    /** Without the bauble fall damage lands; with it the hit is canceled and the bauble wears. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void fallBaubleBlocksFallDamage(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        var sources = helper.getLevel().damageSources();

        maid.hurt(sources.fall(), 6.0F);
        boolean damagedWithoutBauble = maid.getHealth() < maid.getMaxHealth();

        maid.setHealth(maid.getMaxHealth());
        ItemStack bauble = new ItemStack(ModItems.FALL_PROTECT_BAUBLE);
        maid.getBaubles().setItem(0, bauble);
        boolean blocked = !maid.hurt(sources.fall(), 6.0F);
        boolean fullHealth = maid.getHealth() == maid.getMaxHealth();
        int worn = bauble.getDamageValue();

        maid.discard();
        helper.assertTrue(damagedWithoutBauble, "fall damage must apply without a bauble");
        helper.assertTrue(blocked, "fall protect bauble must cancel the hit");
        helper.assertTrue(fullHealth, "blocked hit must leave health unchanged");
        helper.assertTrue(worn == 1, "fall protect bauble must wear by 1");
        helper.succeed();
    }

    /** Fire damage is canceled, the bauble wears, and the maid gains fire resistance. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void fireBaubleBlocksFireDamage(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawn(MaidEntity.TYPE, 4, 1, 4);
        var sources = helper.getLevel().damageSources();

        maid.hurt(sources.onFire(), 5.0F);
        boolean damagedWithoutBauble = maid.getHealth() < maid.getMaxHealth();

        maid.setHealth(maid.getMaxHealth());
        ItemStack bauble = new ItemStack(ModItems.FIRE_PROTECT_BAUBLE);
        maid.getBaubles().setItem(0, bauble);
        boolean blocked = !maid.hurt(sources.onFire(), 5.0F);
        boolean fullHealth = maid.getHealth() == maid.getMaxHealth();
        boolean resistance = maid.hasEffect(MobEffects.FIRE_RESISTANCE);
        int worn = bauble.getDamageValue();

        maid.discard();
        helper.assertTrue(damagedWithoutBauble, "fire damage must apply without a bauble");
        helper.assertTrue(blocked, "fire protect bauble must cancel the hit");
        helper.assertTrue(fullHealth, "blocked hit must leave health unchanged");
        helper.assertTrue(resistance, "fire protect bauble must grant fire resistance");
        helper.assertTrue(worn == 1, "fire protect bauble must wear by 1");
        helper.succeed();
    }

    /**
     * The magnet bauble widens the pickup range: an item 5 blocks away is ignored at
     * PickType 1 (base range 2) and pulled in once the magnet is equipped.
     */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 150)
    public void magnetExtendsPickupRange(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawnWithNoFreeWill(MaidEntity.TYPE, 4, 1, 4);
        maid.setNoAi(true);
        maid.tame(helper.makeMockPlayer());
        maid.setPickType(1);
        // The pickup box is AABB(blockPosition).inflate(range, 2, range): a unit cube
        // inflated by 2 reaches +3 from the maid's block corner, so the item must sit
        // beyond z=7 to be out of the base range (and within z=11 for the magnet).
        helper.spawnItem(Items.DIAMOND, 4, 1, 9);

        helper.runAfterDelay(40, () -> {
            boolean outOfRange = !contains(maid.getInventory(), Items.DIAMOND);
            if (!outOfRange) {
                maid.discard();
                helper.fail("item must stay outside the base pickup range");
                return;
            }
            maid.getBaubles().setItem(0, new ItemStack(ModItems.ITEM_MAGNET_BAUBLE));
            helper.runAfterDelay(40, () -> {
                boolean picked = contains(maid.getInventory(), Items.DIAMOND);
                maid.discard();
                helper.assertTrue(picked, "magnet bauble must extend pickup range to the item");
                helper.succeed();
            });
        });
    }

    /** With the attack task set and a sword equipped, the maid targets a nearby hostile. */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void attackTaskTargetsHostile(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        helper.setNight();

        MaidEntity maid = helper.spawnWithNoFreeWill(MaidEntity.TYPE, 4, 1, 4);
        maid.setNoAi(true);
        maid.tame(helper.makeMockPlayer());
        maid.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        maid.setTask(MaidTasks.ATTACK);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 6, 1, 6);
        zombie.setNoAi(true);

        helper.runAfterDelay(35, () -> {
            boolean targeted = maid.getTarget() == zombie;
            maid.discard();
            zombie.discard();
            helper.assertTrue(targeted, "attack task must target the nearby hostile mob");
            helper.succeed();
        });
    }

    /**
     * A tamed maid placed far beyond the 12-block limit teleports back near her owner.
     * The maid waits outside the structure on the natural floor; valid landing spots
     * (air over the stone floor, never within 2 blocks of the owner) are rolled around
     * the owner every 40 ticks, so the test allows several rounds before asserting.
     */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 250)
    public void teleportToOwner(GameTestHelper helper) {
        disableNaturalSpawns(helper);
        buildFloor(helper);
        MaidEntity maid = helper.spawnWithNoFreeWill(MaidEntity.TYPE, 4, 1, 20);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        standOnFloor(helper, owner);
        maid.tame(owner);
        double startDistanceSq = maid.distanceToSqr(owner);

        helper.runAfterDelay(220, () -> {
            boolean alive = maid.isAlive();
            double endDistanceSq = maid.distanceToSqr(owner);
            maid.discard();
            removePlayer(helper, owner);
            helper.assertTrue(startDistanceSq > 144.0, "maid must start beyond teleport range");
            helper.assertTrue(alive, "maid must survive until teleporting");
            helper.assertTrue(endDistanceSq <= 144.0, "maid must teleport back within range of the owner");
            helper.succeed();
        });
    }

    /** An 8x8 stone floor at structure y=0 so spawned entities have ground to stand on. */
    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    /** Places a player on the test floor so it never falls while the test runs. */
    private static void standOnFloor(GameTestHelper helper, Entity entity) {
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1, 4.5));
        entity.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    }

    /** Prevents naturally spawned mobs from wandering into concurrently running tests. */
    private static void disableNaturalSpawns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
    }

    /** Removes a mock server player from the level and the player list at test end. */
    private static void removePlayer(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static long countItem(Player player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).count();
    }

    private static boolean contains(SimpleContainer container, Item item) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }
}
