package com.venommod.venom.tile;
import com.venommod.venom.capability.SymbioteType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
public class TileContainmentVat extends TileEntity {
    private SymbioteType storedType = SymbioteType.NONE;
    public boolean isFilled() { return storedType != SymbioteType.NONE; }
    public SymbioteType getStoredType() { return storedType; }
    public void setStoredType(SymbioteType value) { storedType = value == null ? SymbioteType.NONE : value; markDirty(); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) { super.writeToNBT(tag); tag.setString("storedType", storedType.name()); return tag; }
    @Override public void readFromNBT(NBTTagCompound tag) { super.readFromNBT(tag); storedType = SymbioteType.fromName(tag.getString("storedType")); }
}
