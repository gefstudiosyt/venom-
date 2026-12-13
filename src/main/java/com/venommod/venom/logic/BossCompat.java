package com.venommod.venom.logic;

import java.util.UUID;

import com.venommod.venom.Reference;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Compatibility layer: a creature the hive has taken over (vanilla or modded bosses included)
 * must never hurt its owner or the owner's followers, whichever way the damage reaches them.
 * It covers the direct attacker, the projectile's shooter, explosions of fireballs and wither skulls,
 * and clears any target or revenge target the creature still holds.
 */
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class BossCompat {
    private BossCompat() {}

    /** True when a creature under {@code thrall}'s control must not harm {@code other}. */
    private static boolean shielded(Entity thrall, Entity other) {
        if (thrall == null || other == null || thrall == other) return false;
        if (thrall instanceof com.venommod.venom.entity.EntityBabySymbioteSlug) return false;
        if (!ThrallHelper.isThrall(thrall)) return false;
        UUID owner = ThrallHelper.owner(thrall);
        if (owner == null) return false;
        return owner.equals(other.getUniqueID()) || ThrallHelper.isOwnedBy(other, owner);
    }

    private static Entity shooterOf(Entity projectile) {
        if (projectile instanceof EntityFireball) return ((EntityFireball) projectile).shootingEntity;
        if (projectile instanceof EntityArrow) return ((EntityArrow) projectile).shootingEntity;
        if (projectile instanceof EntityThrowable) return ((EntityThrowable) projectile).getThrower();
        return null;
    }

    private static boolean harmful(DamageSource source, Entity victim) {
        if (source == null) return false;
        if (shielded(source.getTrueSource(), victim) || shielded(source.getImmediateSource(), victim)) return true;
        Entity shooter = shooterOf(source.getImmediateSource());
        if (shielded(shooter, victim)) return true;
        // Explosions of wither skulls and fireballs carry no attacker in 1.12: a controlled boss close by is the cause.
        if (source.isExplosion() && source.getTrueSource() == null && victim != null) {
            AxisAlignedBB box = victim.getEntityBoundingBox().grow(14.0D);
            for (EntityLiving near : victim.world.getEntitiesWithinAABB(EntityLiving.class, box)) {
                if (!near.isNonBoss() && shielded(near, victim)) return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!VenomConfig.hive.bossCompat || event.getEntityLiving().world.isRemote) return;
        if (harmful(event.getSource(), event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!VenomConfig.hive.bossCompat || event.getEntityLiving().world.isRemote) return;
        if (harmful(event.getSource(), event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onProjectile(ProjectileImpactEvent event) {
        Entity projectile = event.getEntity();
        if (!VenomConfig.hive.bossCompat || projectile.world.isRemote) return;
        RayTraceResult hit = event.getRayTraceResult();
        if (hit == null || hit.entityHit == null) return;
        if (shielded(shooterOf(projectile), hit.entityHit)) {
            event.setCanceled(true);
            if (projectile instanceof EntityFireball) projectile.setDead();
        }
    }

    /** Every tick: a controlled creature drops any target or revenge target that is its owner or hive. */
    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!VenomConfig.hive.bossCompat || !(event.getEntityLiving() instanceof EntityLiving)) return;
        EntityLiving creature = (EntityLiving) event.getEntityLiving();
        if (creature.world.isRemote || !ThrallHelper.isThrall(creature)) return;
        EntityLivingBase target = creature.getAttackTarget();
        if (target != null && shielded(creature, target)) creature.setAttackTarget(null);
        EntityLivingBase revenge = creature.getRevengeTarget();
        if (revenge != null && shielded(creature, revenge)) creature.setRevengeTarget(null);
    }
}
