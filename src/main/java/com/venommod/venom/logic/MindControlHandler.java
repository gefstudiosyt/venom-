package com.venommod.venom.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.network.MessageSyncSymbiote;
import com.venommod.venom.network.PacketHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.entity.EntityLiving;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class MindControlHandler {
    private MindControlHandler() {}

    public static void askBondLevel(EntityPlayer player) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == com.venommod.venom.capability.SymbioteType.NONE) return;

        int level = cap.getPhase().ordinal();
        if (level < 3) {
            player.sendMessage(new TextComponentString("§5[Venom] §7Not yet. Let our bond reach Phase 3, then ask again."));
            return;
        }

        String name = cap.getType().getDisplayName();
        StringBuilder message = new StringBuilder("\u00a75[").append(name).append("] \u00a7fYour bond is at Phase ")
                .append(level).append(". ").append(DialogueHandler.statusVoice(level));
        if (level < 10) {
            long remaining = Math.max(0L, BondProgression.ticksForPhase(level + 1) - cap.getBondTicks());
            message.append(" Phase ").append(level + 1).append(" is approaching (")
                    .append(formatDuration(remaining)).append(").");
        } else {
            int capacity = BondProgression.hiveCapacity(cap);
            int sluglings = 0;
            int controlled = 0;
            for (Entity entity : new ArrayList<Entity>(player.world.loadedEntityList)) {
                if (!ThrallHelper.isOwnedBy(entity, player.getUniqueID())) continue;
                if (entity instanceof EntityBabySymbioteSlug) sluglings++;
                else if (ThrallHelper.isThrall(entity)) controlled++;
            }
            message.append(" Hive slots: ").append(cap.getHiveFollowers())
                    .append("/").append(capacity).append(" (").append(sluglings)
                    .append(" sluglings, ").append(controlled).append(" controlled creatures).");
            if (capacity < BondProgression.maxCapacity(cap)) {
                message.append(" Next hive slot in ")
                        .append(formatDuration(BondProgression.ticksUntilNextHiveSlot(cap))).append(".");
            } else {
                message.append(" Our hive has reached its current maximum capacity.");
            }
            message.append(" Summon with J; command a takeover with N.");
            if (cap.getType() == com.venommod.venom.capability.SymbioteType.ROYAL) {
                message.append(" As the Royal Symbiote we can fuse sluglings (K) and command the hive (Y).");
            }
        }
        if (level >= 3) {
            String extra = (HungerHandler.statusText(player) + " " + TraitHandler.statusText(player)).trim();
            if (!extra.isEmpty()) message.append(" ").append(extra);
        }
        player.sendMessage(new TextComponentString(message.toString()));
        if (VenomConfig.biomass.enabled) {
            player.sendMessage(new TextComponentString("\u00a75[" + name + "] \u00a77Biomass: "
                    + cap.getBiomass() + "/" + VenomConfig.biomass.maxBiomass + "."));
        }
    }

    public static void summonSlug(EntityPlayer player) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getPhase().ordinal() < 10) {
            player.sendMessage(new TextComponentString("§5[Venom] §7Only a Phase 10 bond can call the sluglings."));
            return;
        }

        int capacity = BondProgression.hiveCapacity(cap);
        if (cap.getHiveFollowers() + SlugLevels.slotCost(1) > capacity) {
            player.sendMessage(new TextComponentString("§5[Venom] §7The hive is full: "
                    + cap.getHiveFollowers() + "/" + capacity + ". Our capacity grows as the bond matures."));
            return;
        }

        boolean royal = cap.getType() == com.venommod.venom.capability.SymbioteType.ROYAL;
        int cost = VenomConfig.biomass.enabled && !royal ? VenomConfig.biomass.slugCost : 0;
        if (cost > 0 && !BiomassHandler.spend(player, cost)) {
            player.sendMessage(new TextComponentString("\u00a75[Venom] \u00a77We need " + cost
                    + " biomass to birth another slugling. Hunt, and we will have it."));
            return;
        }

        EntityBabySymbioteSlug slug = new EntityBabySymbioteSlug(player.world);
        slug.setOwnerId(player.getUniqueID());
        double angle = player.world.rand.nextDouble() * Math.PI * 2.0D;
        double radius = 1.0D + player.world.rand.nextDouble();
        double x = player.posX + Math.cos(angle) * radius;
        double z = player.posZ + Math.sin(angle) * radius;
        BlockPos ground = new BlockPos(x, player.posY, z);
        slug.setPosition(x, ground.getY(), z);

        if (player.world.spawnEntity(slug)) {
            cap.setHiveFollowers(cap.getHiveFollowers() + SlugLevels.slotCost(1));
            sync(player, cap);
            player.sendMessage(new TextComponentString("§5[Venom] §fA loyal slugling joins the hive. "
                    + cap.getHiveFollowers() + "/" + capacity + " hive slots."));
        } else {
            BiomassHandler.add(player, cost);
            player.sendMessage(new TextComponentString("§5[Venom] §7There is no room for a slugling here."));
        }
    }

    /** N: starts a creature takeover (see TakeoverHandler). */
    public static void controlNearest(EntityPlayer player) {
        TakeoverHandler.start(player);
    }

    public static void releaseFollowerCount(Entity entity) {
        UUID ownerId = entity instanceof EntityBabySymbioteSlug
                ? ((EntityBabySymbioteSlug) entity).getOwnerId() : ThrallHelper.owner(entity);
        if (ownerId == null || entity.world.isRemote) return;
        EntityPlayer owner = entity.world.getPlayerEntityByUUID(ownerId);
        if (owner == null || !owner.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = owner.getCapability(CapabilityHandler.SYMBIOTE, null);
        int slots = entity instanceof EntityBabySymbioteSlug
                ? SlugLevels.slotCost(((EntityBabySymbioteSlug) entity).getLevel())
                : Math.max(1, entity.getEntityData().getInteger(TakeoverHandler.SLOTS_TAG));
        cap.setHiveFollowers(Math.max(0, cap.getHiveFollowers() - slots));
        sync(owner, cap);
    }

    private static void sync(EntityPlayer player, ISymbiote cap) {
        if (player instanceof EntityPlayerMP) {
            PacketHandler.CHANNEL.sendTo(new MessageSyncSymbiote(cap), (EntityPlayerMP) player);
        }
    }

    private static String formatDuration(long ticks) {
        long totalSeconds = Math.max(0L, ticks) / 20L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return minutes + "m " + seconds + "s";
    }

    @Mod.EventBusSubscriber
    public static class ThrallEvents {
        @SubscribeEvent
        public static void update(LivingEvent.LivingUpdateEvent event) {
            if (!(event.getEntityLiving() instanceof EntityLiving) || event.getEntityLiving().world.isRemote) return;
            EntityLiving creature = (EntityLiving) event.getEntityLiving();
            if (!ThrallHelper.isThrall(creature)) return;

            UUID ownerId = ThrallHelper.owner(creature);
            if (ownerId == null) return;
            EntityPlayer owner = creature.world.getPlayerEntityByUUID(ownerId);

            if (owner != null && owner.isEntityAlive()) {
                EntityLivingBase target = owner.getLastAttackedEntity();
                if (target != null && target.isEntityAlive() && target != creature
                        && !ThrallHelper.isOwnedBy(target, ownerId)) {
                    creature.setAttackTarget(target);
                } else if (creature.getAttackTarget() != null
                        && (!creature.getAttackTarget().isEntityAlive()
                        || ThrallHelper.isOwnedBy(creature.getAttackTarget(), ownerId))) {
                    creature.setAttackTarget(null);
                }

                if (creature.getAttackTarget() == null && creature.getDistanceSq(owner) > 64.0D
                        && creature.ticksExisted % 20 == 0) {
                    creature.getNavigator().tryMoveToEntityLiving(owner, 1.0D);
                }
            }

            long end = creature.getEntityData().getLong("VenomThrallUntil");
            if (end > 0L && creature.world.getTotalWorldTime() >= end) {
                MindControlHandler.releaseFollowerCount(creature);
                ThrallHelper.clear(creature);
                creature.setAttackTarget(null);
            }
        }
    }

    @Mod.EventBusSubscriber
    public static class ThrallProtection {
        private static boolean protectedFrom(Entity thrall, Entity other) {
            UUID ownerId = thrall instanceof EntityBabySymbioteSlug
                    ? ((EntityBabySymbioteSlug) thrall).getOwnerId() : ThrallHelper.owner(thrall);
            if (ownerId == null || other == null) return false;
            if (!(thrall instanceof EntityBabySymbioteSlug) && !ThrallHelper.isThrall(thrall)) return false;
            return ownerId.equals(other.getUniqueID()) || ThrallHelper.isOwnedBy(other, ownerId);
        }

        @SubscribeEvent
        public static void onTarget(LivingSetAttackTargetEvent event) {
            if (event.getEntityLiving().world.isRemote || !(event.getEntityLiving() instanceof EntityLiving)) return;
            if (protectedFrom(event.getEntityLiving(), event.getTarget())) {
                ((EntityLiving) event.getEntityLiving()).setAttackTarget(null);
            }
        }

        @SubscribeEvent
        public static void onAttack(LivingAttackEvent event) {
            Entity attacker = event.getSource().getTrueSource();
            if (attacker != null && protectedFrom(attacker, event.getEntityLiving())) {
                event.setCanceled(true);
            }
        }
    }
}
