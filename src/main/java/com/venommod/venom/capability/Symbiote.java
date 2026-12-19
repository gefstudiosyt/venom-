package com.venommod.venom.capability;

public class Symbiote implements ISymbiote {
    private BondPhase phase = BondPhase.PHASE_0;
    private SymbioteType type = SymbioteType.NONE;
    private boolean suitActive;
    private int abilityCooldown;
    private int mindControlCooldown;
    private int retractCooldown;
    private int hiveFollowers;
    private long bondTicks;
    private int biomass;
    private int mutations;

    @Override public BondPhase getPhase() { return phase; }
    @Override public void setPhase(BondPhase value) { phase = value == null ? BondPhase.PHASE_0 : value; }
    @Override public SymbioteType getType() { return type; }
    @Override public void setType(SymbioteType value) { type = value == null ? SymbioteType.NONE : value; }
    @Override public boolean isSuitActive() { return suitActive; }
    @Override public void setSuitActive(boolean value) { suitActive = value; }
    @Override public int getAbilityCooldown() { return abilityCooldown; }
    @Override public void setAbilityCooldown(int value) { abilityCooldown = Math.max(0, value); }
    @Override public int getMindControlCooldown() { return mindControlCooldown; }
    @Override public void setMindControlCooldown(int value) { mindControlCooldown = Math.max(0, value); }
    @Override public int getRetractCooldown() { return retractCooldown; }
    @Override public void setRetractCooldown(int value) { retractCooldown = Math.max(0, value); }
    @Override public long getBondTicks() { return bondTicks; }
    @Override public void setBondTicks(long value) { bondTicks = Math.max(0L, value); }
    @Override public int getHiveFollowers() { return hiveFollowers; }
    @Override public void setHiveFollowers(int value) { hiveFollowers = Math.max(0, value); }

    @Override public int getMutations() { return mutations; }
    @Override public void setMutations(int value) { mutations = Math.max(0, value); }

    @Override public int getBiomass() { return biomass; }
    @Override public void setBiomass(int value) { biomass = Math.max(0, value); }

    @Override
    public void copyFrom(ISymbiote other) {
        if (other == null) return;
        setPhase(other.getPhase());
        setType(other.getType());
        setSuitActive(other.isSuitActive());
        setAbilityCooldown(other.getAbilityCooldown());
        setMindControlCooldown(other.getMindControlCooldown());
        setRetractCooldown(other.getRetractCooldown());
        setBondTicks(other.getBondTicks());
        setHiveFollowers(other.getHiveFollowers());
        setBiomass(other.getBiomass());
        setMutations(other.getMutations());
    }
}
