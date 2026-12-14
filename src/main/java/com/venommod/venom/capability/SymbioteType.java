package com.venommod.venom.capability;

/** Appending new types keeps old ordinals stable for synced packets; NBT stores the name. */
public enum SymbioteType {
    NONE("none", "none", "None", 1.0F),
    VENOM("symbiote_suit", "symbiote", "Venom", 1.0F),
    CARNAGE("carnage_suit", "carnage", "Carnage Venom", 1.0F),
    ANTI_VENOM("antivenom_suit", "antivenom", "Anti-Venom", 1.0F),
    /** Cold, water-bound: breathes underwater and resists fire better. */
    AZURE("azure_suit", "azure", "Azure Venom", 0.7F),
    /** Photosynthetic: regenerates under open sky by day, burns much worse. */
    VERDANT("verdant_suit", "verdant", "Verdant Venom", 1.4F),
    /** Electric: faster and hastier, but water shorts the suit out. */
    VOLT("volt_suit", "volt", "Volt Venom", 1.0F),
    /** Stealthy: turns invisible while sneaking, but is twice as sensitive to loud sounds. */
    PHANTOM("phantom_suit", "phantom", "Phantom Venom", 1.0F),
    /** The hive king: at Phase 10 it unlocks slug fusion, Royal commands and a bigger hive. */
    ROYAL("royal_suit", "royal", "Royal Venom", 1.0F),
    /** The brute: armoured and hard to move, with a stronger fist, but a bit more sensitive to fire. */
    RIOT("riot_suit", "riot", "Riot Venom", 1.15F);

    private final String suitTexture;
    private final String entityTexture;
    private final String displayName;
    private final float fireFactor;

    SymbioteType(String suitTexture, String entityTexture, String displayName, float fireFactor) {
        this.suitTexture = suitTexture;
        this.entityTexture = entityTexture;
        this.displayName = displayName;
        this.fireFactor = fireFactor;
    }

    public String getSuitTexture() { return suitTexture; }
    public String getEntityTexture() { return entityTexture; }
    public String getDisplayName() { return displayName; }
    /** Multiplies the configured fire damage multiplier. */
    public float getFireFactor() { return fireFactor; }
    /** The four rare mutations that can crash with a meteor. */
    public boolean isRareMutation() {
        return ordinal() >= AZURE.ordinal() && this != ROYAL && this != RIOT;
    }

    public static SymbioteType fromName(String value) {
        if (value == null) return NONE;
        try { return valueOf(value.toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException ex) { return NONE; }
    }
}
