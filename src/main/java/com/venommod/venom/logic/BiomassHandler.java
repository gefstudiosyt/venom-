package com.venommod.venom.logic;

import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Biomass: the resource the symbiote gathers from defeated hostile creatures.
 * It heals the host and the sluglings, pays for new sluglings and mends a broken suit.
 * All values are configurable; it is only shown when the player asks (H).
 */
@Mod.EventBusSubscriber
public final class BiomassHandler {
    private BiomassHandler() {}

    private static ISymbiote cap(EntityPlayer player) {
        return player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                ? player.getCapability(CapabilityHandler.SYMBIOTE, null) : null;
    }

    public static int get(EntityPlayer player) {
        ISymbiote cap = cap(player);
        return cap == null ? 0 : cap.getBiomass();
    }

    public static void add(EntityPlayer player, int amount) {
        if (player.world.isRemote || amount <= 0 || !VenomConfig.biomass.enabled) return;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;
        cap.setBiomass(Math.min(VenomConfig.biomass.maxBiomass, cap.getBiomass() + amount));
        CapabilityHandler.sync(player);
    }

    /** Pays the cost if the player has enough. A cost of 0 (or biomass turned off) is always free. */
    public static boolean spend(EntityPlayer player, int amount) {
        if (amount <= 0 || !VenomConfig.biomass.enabled) return true;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getBiomass() < amount) return false;
        cap.setBiomass(cap.getBiomass() - amount);
        CapabilityHandler.sync(player);
        return true;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || !VenomConfig.biomass.enabled || !(victim instanceof IMob)) return;
        if (victim instanceof EntityPlayer || ThrallHelper.isHiveMember(victim)) return;

        Entity source = event.getSource().getTrueSource();
        if (source == null) return;
        EntityPlayer owner = null;
        boolean byHive = false;
        if (source instanceof EntityPlayer) {
            owner = (EntityPlayer) source;
        } else {
            UUID id = source instanceof EntityBabySymbioteSlug
                    ? ((EntityBabySymbioteSlug) source).getOwnerId() : ThrallHelper.owner(source);
            if (id != null) {
                owner = victim.world.getPlayerEntityByUUID(id);
                byHive = true;
            }
        }
        if (owner == null) return;
        ISymbiote cap = cap(owner);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;

        boolean strong = victim.getMaxHealth() >= VenomConfig.biomass.strongHealth;
        double gain = victim.getMaxHealth() / VenomConfig.biomass.healthPerBiomass;
        if (strong) gain *= VenomConfig.biomass.strongMultiplier;
        if (byHive) gain *= VenomConfig.biomass.hiveKillPercent / 100.0D;
        add(owner, Math.max(1, (int) Math.round(gain)));

        if (strong && !byHive) {
            DialogueHandler.say(owner, DialogueHandler.Trigger.KILL_STRONG, false);
        }
    }

    /** The symbiote spends biomass on its own to keep the host and the sluglings alive. */
    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || !VenomConfig.biomass.enabled || !VenomConfig.biomass.autoUse) return;
        if (player.ticksExisted % 20 != 3) return;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE || cap.getPhase().ordinal() < 3) return;

        if (player.ticksExisted % 40 == 3 && VenomConfig.biomass.healCost > 0
                && player.isEntityAlive() && player.getHealth() < player.getMaxHealth() * 0.5F
                && spend(player, VenomConfig.biomass.healCost)) {
            player.heal((float) VenomConfig.biomass.healAmount);
        }

        if (cap.getPhase().ordinal() >= 10 && player.ticksExisted % 100 == 3
                && VenomConfig.biomass.slugHealCost > 0) {
            for (EntityBabySymbioteSlug slug : player.world.getEntitiesWithinAABB(
                    EntityBabySymbioteSlug.class, player.getEntityBoundingBox().grow(VenomConfig.hive.radius))) {
                if (slug.isEntityAlive() && slug.isOwnedBy(player.getUniqueID())
                        && slug.getHealth() < slug.getMaxHealth()) {
                    if (!spend(player, VenomConfig.biomass.slugHealCost)) break;
                    slug.heal(4.0F);
                }
            }
        }
    }
}
