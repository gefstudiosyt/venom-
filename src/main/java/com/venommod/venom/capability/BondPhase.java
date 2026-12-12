package com.venommod.venom.capability;

public enum BondPhase {
    PHASE_0,
    PHASE_1,
    PHASE_2,
    PHASE_3,
    PHASE_4,
    PHASE_5,
    PHASE_6,
    PHASE_7,
    PHASE_8,
    PHASE_9,
    PHASE_10;

    public static BondPhase fromOrdinal(int value) {
        if (value < 0 || value >= values().length) {
            return PHASE_0;
        }
        return values()[value];
    }

    public int getLevel() {
        return ordinal();
    }
}
