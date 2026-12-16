package com.github.tartaricacid.touhoulittlemaid.entity;

/** Per-entity-type attack policy, ported from the reference's MonsterType. */
public enum MonsterType {
    FRIENDLY, NEUTRAL, HOSTILE;

    public MonsterType next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
