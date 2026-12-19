package com.venommod.venom.capability;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.capabilities.Capability;

public class SymbioteStorage implements Capability.IStorage<ISymbiote> {
    @Override
    public NBTBase writeNBT(Capability<ISymbiote> capability, ISymbiote value,
                            net.minecraft.util.EnumFacing side) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", value.getType().name());
        tag.setInteger("phase", value.getPhase().ordinal());
        tag.setBoolean("suit", value.isSuitActive());
        tag.setInteger("abilityCooldown", value.getAbilityCooldown());
        tag.setInteger("mindCooldown", value.getMindControlCooldown());
        tag.setInteger("retractCooldown", value.getRetractCooldown());
        tag.setLong("bondTicks", value.getBondTicks());
        tag.setInteger("hiveFollowers", value.getHiveFollowers());
        tag.setInteger("biomass", value.getBiomass());
        tag.setInteger("mutations", value.getMutations());
        return tag;
    }

    @Override
    public void readNBT(Capability<ISymbiote> capability, ISymbiote value,
                        net.minecraft.util.EnumFacing side, NBTBase nbt) {
        if (!(nbt instanceof NBTTagCompound)) return;
        NBTTagCompound tag = (NBTTagCompound) nbt;
        value.setType(SymbioteType.fromName(tag.getString("type")));
        value.setPhase(BondPhase.fromOrdinal(tag.getInteger("phase")));
        value.setSuitActive(tag.getBoolean("suit"));
        value.setAbilityCooldown(tag.getInteger("abilityCooldown"));
        value.setMindControlCooldown(tag.getInteger("mindCooldown"));
        value.setRetractCooldown(tag.getInteger("retractCooldown"));
        value.setBondTicks(tag.getLong("bondTicks"));
        value.setHiveFollowers(tag.getInteger("hiveFollowers"));
        value.setBiomass(tag.getInteger("biomass"));
        value.setMutations(tag.getInteger("mutations"));
    }
}
