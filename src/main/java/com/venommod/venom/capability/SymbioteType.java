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
    RIOT("riot_suit", "riot", "Riot Venom", 1.15F),
    /** Forged in fire: fire-proof while suited, but water cools it and slows the host. */
    EMBER("ember_suit", "ember", "Ember Venom", 0.25F),
    /** Earth-bound: digs faster and sees in the dark underground. */
    QUARRY("quarry_suit", "quarry", "Quarry Venom", 1.0F),
    /** Night-born: strong after dark, sapped by open sunlight. */
    ECLIPSE("eclipse_suit", "eclipse", "Eclipse Venom", 1.0F),
    /** Toxic: immune to poison and wither, and poisons hostile creatures around it. */
    TOXIN("toxin_suit", "toxin", "Toxin", 1.0F),
    /** Disciplined and quick: speed and jump while suited. */
    AGENT_VENOM("agent_suit", "agent", "Agent Venom", 1.0F),
    /** Ruler of darkness: strength, resistance and a chilling aura that slows hostile creatures. */
    KING_IN_BLACK("king_suit", "king", "King in Black", 1.0F);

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

    /** Liquid colour (0xRRGGBB) of this type's vial. */
    public int getTint() {
        switch (this) {
            case VENOM: return 0x3E6A92;
            case CARNAGE: return 0xC82A3A;
            case ANTI_VENOM: return 0xD9B060;
            case AZURE: return 0x3CC8EB;
            case VERDANT: return 0x78E646;
            case VOLT: return 0xFAD628;
            case PHANTOM: return 0xDC5AFF;
            case ROYAL: return 0xECBC38;
            case RIOT: return 0xFF7A20;
            case EMBER: return 0xFFAA28;
            case QUARRY: return 0x96A05A;
            case ECLIPSE: return 0xAA78FF;
            case TOXIN: return 0x8CE61E;
            case AGENT_VENOM: return 0x8FA8C8;
            case KING_IN_BLACK: return 0x5A4BC8;
            default: return 0xFFFFFF;
        }
    }

    public static SymbioteType fromName(String value) {
        if (value == null) return NONE;
        try { return valueOf(value.toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException ex) { return NONE; }
    }
}
