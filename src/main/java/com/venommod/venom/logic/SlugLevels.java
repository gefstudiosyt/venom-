package com.venommod.venom.logic;

import com.venommod.venom.config.VenomConfig;

/** Stats and hive costs for the four slug levels (1 Normal, 2 Fused, 3 Greater, 4 Royal). */
public final class SlugLevels {
    public static final int MAX = 4;
    private static final String[] NAMES = {"Slugling", "Fused Slug", "Greater Slug", "Royal Slug"};

    private SlugLevels() {}

    public static int clamp(int level) {
        return Math.max(1, Math.min(MAX, level));
    }

    private static double at(double[] values, int level, double fallback) {
        if (values == null || values.length == 0) return fallback;
        return values[Math.min(values.length, clamp(level)) - 1];
    }

    private static int at(int[] values, int level, int fallback) {
        if (values == null || values.length == 0) return fallback;
        return values[Math.min(values.length, clamp(level)) - 1];
    }

    public static double health(int level) { return Math.max(1.0D, at(VenomConfig.royal.health, level, 8.0D)); }
    public static double damage(int level) { return Math.max(0.0D, at(VenomConfig.royal.damage, level, 2.5D)); }
    public static double armor(int level) { return Math.max(0.0D, at(VenomConfig.royal.armor, level, 0.0D)); }
    public static double speed(int level) { return Math.max(0.05D, at(VenomConfig.royal.speed, level, 0.30D)); }

    /** Hive slots a slug of this level occupies. */
    public static int slotCost(int level) { return Math.max(1, at(VenomConfig.royal.slotCost, level, 1)); }

    /** Biomass needed to fuse two slugs into this (resulting) level, 2-4. */
    public static int fusionBiomass(int resultLevel) {
        int[] costs = VenomConfig.royal.fusionBiomass;
        int index = clamp(resultLevel) - 2;
        if (costs == null || costs.length == 0 || index < 0) return 0;
        return Math.max(0, costs[Math.min(costs.length - 1, index)]);
    }

    /** How much a slug counts toward a creature takeover: level 2 is worth 2, and so on. */
    public static int takeoverValue(int level) { return clamp(level); }

    public static String name(int level) { return NAMES[clamp(level) - 1]; }
}
