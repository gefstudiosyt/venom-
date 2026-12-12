package com.venommod.venom.logic;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

public final class ThrallHelper {
    private static final String OWNER = "VenomThrallOwner";
    private static final String UNTIL = "VenomThrallUntil";

    private ThrallHelper() {}

    public static void mark(Entity entity, UUID owner, long until) {
        NBTTagCompound tag = entity.getEntityData();
        tag.setUniqueId(OWNER, owner);
        tag.setLong(UNTIL, until);
    }

    public static boolean isThrall(Entity entity) {
        NBTTagCompound tag = entity.getEntityData();
        if (!tag.hasUniqueId(OWNER)) return false;
        long end = tag.getLong(UNTIL);
        return end == 0L || entity.world.getTotalWorldTime() < end;
    }

    public static UUID owner(Entity entity) {
        return entity.getEntityData().hasUniqueId(OWNER)
                ? entity.getEntityData().getUniqueId(OWNER) : null;
    }

    public static boolean isOwnedBy(Entity entity, UUID owner) {
        UUID actual = entity == null ? null : entity.getEntityData().hasUniqueId(OWNER)
                ? entity.getEntityData().getUniqueId(OWNER) : null;
        if (entity instanceof com.venommod.venom.entity.EntityBabySymbioteSlug) {
            actual = ((com.venommod.venom.entity.EntityBabySymbioteSlug) entity).getOwnerId();
        }
        return owner != null && owner.equals(actual);
    }

    public static boolean isBondedPlayer(Entity entity) {
        if (!(entity instanceof net.minecraft.entity.player.EntityPlayer)
                || !entity.hasCapability(com.venommod.venom.capability.CapabilityHandler.SYMBIOTE, null)) {
            return false;
        }
        return entity.getCapability(com.venommod.venom.capability.CapabilityHandler.SYMBIOTE, null).getType()
                != com.venommod.venom.capability.SymbioteType.NONE;
    }

    public static boolean isHiveMember(Entity entity) {
        return entity != null && (entity instanceof com.venommod.venom.entity.EntityBabySymbioteSlug
                || isThrall(entity) || isBondedPlayer(entity));
    }

    public static void clear(Entity entity) {
        // NBTTagCompound#setUniqueId stores two longs under <key>Most / <key>Least.
        entity.getEntityData().removeTag(OWNER + "Most");
        entity.getEntityData().removeTag(OWNER + "Least");
        entity.getEntityData().removeTag(UNTIL);
    }
}
