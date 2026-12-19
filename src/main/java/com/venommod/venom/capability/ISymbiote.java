package com.venommod.venom.capability;

public interface ISymbiote {
    BondPhase getPhase();
    void setPhase(BondPhase value);
    SymbioteType getType();
    void setType(SymbioteType value);
    boolean isSuitActive();
    void setSuitActive(boolean value);
    int getAbilityCooldown();
    void setAbilityCooldown(int value);
    int getMindControlCooldown();
    void setMindControlCooldown(int value);
    int getRetractCooldown();
    void setRetractCooldown(int value);
    long getBondTicks();
    void setBondTicks(long value);
    int getHiveFollowers();
    void setHiveFollowers(int value);
    int getBiomass();
    void setBiomass(int value);
    int getMutations();
    void setMutations(int value);
    void copyFrom(ISymbiote other);
}
