package com.venommod.venom.capability;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
public class SymbioteProvider implements ICapabilitySerializable<NBTTagCompound> {
    private final ISymbiote instance = new Symbiote();
    @Override public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing side) { return cap == CapabilityHandler.SYMBIOTE; }
    @Nullable @Override public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing side) {
        return cap == CapabilityHandler.SYMBIOTE ? CapabilityHandler.SYMBIOTE.cast(instance) : null;
    }
    @Override public NBTTagCompound serializeNBT() {
        return (NBTTagCompound) CapabilityHandler.SYMBIOTE.getStorage().writeNBT(CapabilityHandler.SYMBIOTE, instance, null);
    }
    @Override public void deserializeNBT(NBTTagCompound tag) {
        CapabilityHandler.SYMBIOTE.getStorage().readNBT(CapabilityHandler.SYMBIOTE, instance, null, tag);
    }
}
