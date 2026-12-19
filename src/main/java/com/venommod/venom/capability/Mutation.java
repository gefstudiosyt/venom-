package com.venommod.venom.capability;

/** Permanent upgrades the symbiote grows when fed biomass. Stored as bits of one int on the capability. */
public enum Mutation {
    BONE_ARMOR("Bone Armor", "Plates of bone grow under the suit: extra armour."),
    RAZOR_CLAWS("Razor Claws", "Melee hits bite deeper."),
    REGENERATION("Regeneration", "The suit knits wounds quickly when you are badly hurt."),
    SHADOW_MOVEMENT("Shadow Movement", "Sneaking makes you fast, and falls hurt less."),
    ENHANCED_TENDRILS("Enhanced Tendrils", "Tendril attacks reach farther and hit harder."),
    HIVE_MASTER("Hive Master", "The hive can hold more followers."),
    DEVOURER("Devourer", "Kills heal you and feed the symbiote."),
    PREDATOR_SENSE("Predator Sense", "Hostile creatures nearby are revealed to you.");

    private final String displayName;
    private final String description;

    Mutation(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public int bit() { return 1 << ordinal(); }

    public static boolean has(ISymbiote cap, Mutation mutation) {
        return cap != null && (cap.getMutations() & mutation.bit()) != 0;
    }
}
