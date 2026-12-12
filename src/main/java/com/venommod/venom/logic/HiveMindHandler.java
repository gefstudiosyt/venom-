package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Hive mind: bonded players, sluglings and thralls share targets, glow for each other,
 * and warn bonded players about threats.
 */
@Mod.EventBusSubscriber
public class HiveMindHandler {
    private static final String LAST_ALERT = "VenomHiveAlert";

    private static void glow(EntityLivingBase entity) {
        entity.addPotionEffect(new PotionEffect(MobEffects.GLOWING, VenomConfig.hive.glowTicks, 0, true, false));
    }

    private static boolean isThreat(EntityPlayer player, EntityLivingBase target) {
        double radius = VenomConfig.hive.radius;
        return target != null && target != player && target.isEntityAlive()
                && !ThrallHelper.isHiveMember(target) && player.getDistanceSq(target) <= radius * radius;
    }

    /** The creature this player has recently fought, or null. */
    public static EntityLivingBase pickThreat(EntityPlayer player) {
        EntityLivingBase target = player.getLastAttackedEntity();
        if (player.ticksExisted - player.getLastAttackedEntityTime() < 200 && isThreat(player, target)) return target;
        target = player.getRevengeTarget();
        if (player.ticksExisted - player.getRevengeTimer() < 200 && isThreat(player, target)) return target;
        return null;
    }

    /** Marks the threat and sends every hive member near the source after it. */
    public static void alert(World world, EntityLivingBase source, EntityLivingBase threat) {
        if (world.isRemote) return;
        double radius = VenomConfig.hive.radius;
        glow(threat);
        for (EntityLivingBase member : world.getEntitiesWithinAABB(
                EntityLivingBase.class, source.getEntityBoundingBox().grow(radius))) {
            if (member == source || member == threat || !ThrallHelper.isHiveMember(member)) continue;
            if (member instanceof EntityLiving) {
                ((EntityLiving) member).setAttackTarget(threat);
            } else if (member instanceof EntityPlayer) {
                int last = member.getEntityData().getInteger(LAST_ALERT);
                if (last != threat.getEntityId()) {
                    member.getEntityData().setInteger(LAST_ALERT, threat.getEntityId());
                    ((EntityPlayer) member).sendStatusMessage(
                            new TextComponentString("§5[Hive] §f" + threat.getName() + " is a threat!"), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void update(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.ticksExisted % VenomConfig.hive.alertIntervalTicks != 0
                || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == SymbioteType.NONE) return;

        double radius = VenomConfig.hive.radius;
        for (EntityLivingBase member : player.world.getEntitiesWithinAABB(
                EntityLivingBase.class, player.getEntityBoundingBox().grow(radius))) {
            if (member != player && ThrallHelper.isHiveMember(member)) glow(member);
        }
        EntityLivingBase threat = pickThreat(player);
        if (threat != null) alert(player.world, player, threat);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || !ThrallHelper.isHiveMember(victim)) return;
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityLivingBase) || source == victim || ThrallHelper.isHiveMember(source)) return;
        alert(victim.world, victim, (EntityLivingBase) source);
    }
}
