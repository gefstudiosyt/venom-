package com.venommod.venom.logic;

import com.venommod.venom.capability.BondPhase;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;

/** Shared progression thresholds for the server, status query, and hive capacity. */
public final class BondProgression {
    private BondProgression() {}

    public static BondPhase phaseForTicks(long ticks) {
        BondPhase phase = BondPhase.PHASE_1;
        if (ticks >= ticksForPhase(2)) phase = BondPhase.PHASE_2;
        if (ticks >= ticksForPhase(3)) phase = BondPhase.PHASE_3;
        if (ticks >= ticksForPhase(4)) phase = BondPhase.PHASE_4;
        if (ticks >= ticksForPhase(5)) phase = BondPhase.PHASE_5;
        if (ticks >= ticksForPhase(6)) phase = BondPhase.PHASE_6;
        if (ticks >= ticksForPhase(7)) phase = BondPhase.PHASE_7;
        if (ticks >= ticksForPhase(8)) phase = BondPhase.PHASE_8;
        if (ticks >= ticksForPhase(9)) phase = BondPhase.PHASE_9;
        if (ticks >= ticksForPhase(10)) phase = BondPhase.PHASE_10;
        return phase;
    }

    public static long ticksForPhase(int phase) {
        switch (phase) {
            case 2: return VenomConfig.bond.ticksForPhase2;
            case 3: return VenomConfig.bond.ticksForPhase3;
            case 4: return VenomConfig.bond.ticksForPhase4;
            case 5: return VenomConfig.bond.ticksForPhase5;
            case 6: return VenomConfig.bond.ticksForPhase6;
            case 7: return VenomConfig.bond.ticksForPhase7;
            case 8: return VenomConfig.bond.ticksForPhase8;
            case 9: return VenomConfig.bond.ticksForPhase9;
            case 10: return VenomConfig.bond.ticksForPhase10;
            default: return 0L;
        }
    }

    /**
     * At Phase 10 the hive begins with three follower slots. It gains one
     * extra slot every configured interval, up to the configured maximum.
     */
    public static int hiveCapacity(ISymbiote symbiote) {
        int base = baseHiveCapacity(symbiote);
        return base > 0 && com.venommod.venom.capability.Mutation.has(symbiote, com.venommod.venom.capability.Mutation.HIVE_MASTER)
                ? base + VenomConfig.mutations.hiveSlots : base;
    }

    private static int baseHiveCapacity(ISymbiote symbiote) {
        if (symbiote == null || symbiote.getPhase().ordinal() < 10) {
            return 0;
        }
        long extraTicks = Math.max(0L, symbiote.getBondTicks() - ticksForPhase(10));
        if (symbiote.getType() == SymbioteType.ROYAL) {
            int royalInterval = Math.max(1, VenomConfig.royal.ticksPerExtraSlot);
            int royalCapacity = VenomConfig.royal.startSlots + (int) (extraTicks / royalInterval);
            return Math.min(Math.max(VenomConfig.royal.startSlots, VenomConfig.royal.maxSlots), royalCapacity);
        }
        int interval = Math.max(1, VenomConfig.hive.ticksPerExtraFollower);
        int capacity = 3 + (int) (extraTicks / interval);
        return Math.min(Math.max(3, VenomConfig.hive.maxFollowers), capacity);
    }

    /** The largest hive this bond can ever reach. */
    public static int maxCapacity(ISymbiote symbiote) {
        int bonus = com.venommod.venom.capability.Mutation.has(symbiote, com.venommod.venom.capability.Mutation.HIVE_MASTER)
                ? VenomConfig.mutations.hiveSlots : 0;
        return bonus + baseMaxCapacity(symbiote);
    }

    private static int baseMaxCapacity(ISymbiote symbiote) {
        return symbiote != null && symbiote.getType() == SymbioteType.ROYAL
                ? Math.max(VenomConfig.royal.startSlots, VenomConfig.royal.maxSlots)
                : Math.max(3, VenomConfig.hive.maxFollowers);
    }

    public static long ticksUntilNextHiveSlot(ISymbiote symbiote) {
        long interval = Math.max(1L, symbiote.getType() == SymbioteType.ROYAL
                ? VenomConfig.royal.ticksPerExtraSlot : VenomConfig.hive.ticksPerExtraFollower);
        long extraTicks = Math.max(0L, symbiote.getBondTicks() - ticksForPhase(10));
        return interval - (extraTicks % interval);
    }
}
