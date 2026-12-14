package com.github.tartaricacid.touhoulittlemaid.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Core favorability rules ported from the reference's FavorabilityManager.
 * Gain triggers are deliberately deferred (PROJECT_BRIEF §4); the death loss is the only live trigger.
 */
public class MaidFavorability {
    public static final int MAX_POINT = 384;
    private static final int[] POINTS = {0, 64, 192, 384};
    private static final int[] HEALTH = {20, 30, 40, 80};
    private static final int[] ATTACK = {2, 3, 4, 6};
    private static final int DEATH_PENALTY = 2;
    private static final int DEATH_COOLDOWN = 12000;
    private static final String COOLDOWN_TAG = "FavorabilityCooldown";

    private final MaidEntity maid;
    private int deathCooldown;

    public MaidFavorability(MaidEntity maid) {
        this.maid = maid;
    }

    public void tick() {
        if (deathCooldown > 0) {
            deathCooldown--;
        }
    }

    public int getLevel() {
        int favorability = maid.getFavorability();
        for (int i = POINTS.length - 1; i >= 0; i--) {
            if (favorability >= POINTS[i]) {
                return i;
            }
        }
        return 0;
    }

    public int nextLevelPoint() {
        int level = getLevel();
        return level >= POINTS.length - 1 ? 0 : POINTS[level + 1] - maid.getFavorability();
    }

    public void add(int point) {
        int levelBefore = getLevel();
        maid.setFavorability(Mth.clamp(maid.getFavorability() + point, 0, MAX_POINT));
        int levelAfter = getLevel();
        if (levelAfter != levelBefore) {
            applyStats(levelAfter, true);
        }
    }

    /** Reduces points but never below the current level's floor, matching the reference. */
    public void reduce(int point) {
        int floor = POINTS[getLevel()];
        maid.setFavorability(Mth.clamp(maid.getFavorability() - point, floor, MAX_POINT));
    }

    /** The one implemented loss trigger: -2 points with a 12000-tick cooldown, no level drop. */
    public void onDeath() {
        if (deathCooldown <= 0) {
            reduce(DEATH_PENALTY);
            deathCooldown = DEATH_COOLDOWN;
        }
    }

    public void applyStats(int level, boolean fullHeal) {
        int index = Mth.clamp(level, 0, HEALTH.length - 1);
        AttributeInstance health = maid.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(HEALTH[index]);
            if (fullHeal || maid.getHealth() > health.getValue()) {
                maid.setHealth((float) health.getValue());
            }
        }
        AttributeInstance attack = maid.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(ATTACK[index]);
        }
    }

    public void save(CompoundTag tag) {
        tag.putInt(COOLDOWN_TAG, deathCooldown);
    }

    public void load(CompoundTag tag) {
        deathCooldown = tag.getInt(COOLDOWN_TAG);
    }
}
