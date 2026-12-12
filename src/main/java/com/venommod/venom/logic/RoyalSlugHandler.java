package com.venommod.venom.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Level 4 Royal Slug behaviour: it commands the weaker sluglings of its owner and can
 * Royal Devour an enemy (tendrils wrap it, then it takes heavy damage).
 */
@Mod.EventBusSubscriber
public final class RoyalSlugHandler {
    private static final class Devour {
        final EntityLivingBase target;
        final long startedAt;

        Devour(EntityLivingBase target, long startedAt) {
            this.target = target;
            this.startedAt = startedAt;
        }
    }

    private static final Map<UUID, Devour> DEVOURS = new HashMap<UUID, Devour>();

    private RoyalSlugHandler() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityBabySymbioteSlug) {
            DEVOURS.remove(event.getEntityLiving().getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityBabySymbioteSlug)) return;
        EntityBabySymbioteSlug slug = (EntityBabySymbioteSlug) event.getEntityLiving();
        if (slug.world.isRemote || slug.getLevel() < 4 || slug.getOwnerId() == null) return;
        EntityPlayer owner = slug.world.getPlayerEntityByUUID(slug.getOwnerId());
        if (owner == null || !owner.isEntityAlive()) {
            DEVOURS.remove(slug.getUniqueID());
            return;
        }
        if (slug.ticksExisted % 40 == 0) commandWeaker(slug);
        tickDevour(slug, owner);
    }

    /** A Royal Slug passes its mode and target on to the weaker sluglings of the same owner. */
    private static void commandWeaker(EntityBabySymbioteSlug royal) {
        double range = VenomConfig.royal.commandRange;
        for (EntityBabySymbioteSlug other : royal.world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class,
                royal.getEntityBoundingBox().grow(range))) {
            if (other == royal || other.getLevel() >= 4 || !other.isEntityAlive()
                    || !other.isOwnedBy(royal.getOwnerId()) || RoyalFusionHandler.isBusy(other)) continue;
            if (other.getMode() != royal.getMode()) other.setMode(royal.getMode());
            EntityLivingBase target = royal.getAttackTarget();
            if (target != null && target.isEntityAlive() && other.getAttackTarget() == null
                    && royal.getMode() != EntityBabySymbioteSlug.MODE_STAY
                    && royal.getMode() != EntityBabySymbioteSlug.MODE_RETURN) {
                other.setAttackTarget(target);
            }
        }
    }

    private static void tickDevour(EntityBabySymbioteSlug slug, EntityPlayer owner) {
        World world = slug.world;
        long now = world.getTotalWorldTime();
        Devour devour = DEVOURS.get(slug.getUniqueID());

        if (devour == null) {
            if (now < slug.devourReadyAt) return;
            EntityLivingBase target = slug.getAttackTarget();
            double range = VenomConfig.royal.devourRange;
            if (target == null || !target.isEntityAlive() || target instanceof EntityPlayer
                    || ThrallHelper.isHiveMember(target) || slug.getDistanceSq(target) > range * range) return;
            DEVOURS.put(slug.getUniqueID(), new Devour(target, now));
            slug.devourReadyAt = now + VenomConfig.royal.devourCooldownTicks;
            world.playSound(null, slug.posX, slug.posY, slug.posZ,
                    ModSounds.SYMBIOTE_WHISPER, SoundCategory.NEUTRAL, 1.2F, 0.4F);
            return;
        }

        EntityLivingBase target = devour.target;
        double abortRange = VenomConfig.royal.devourRange + 4.0D;
        if (!slug.isEntityAlive() || !target.isEntityAlive() || target.world != world
                || slug.getDistanceSq(target) > abortRange * abortRange) {
            DEVOURS.remove(slug.getUniqueID());
            return;
        }

        long elapsed = now - devour.startedAt;
        slug.getNavigator().clearPath();
        if (elapsed % 5 == 0) target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 12, 6, true, false));
        if (target instanceof EntityLiving) ((EntityLiving) target).setAttackTarget(null);

        if (world instanceof WorldServer && elapsed % 2 == 0) {
            WorldServer server = (WorldServer) world;
            // Tendrils rise from the slug to the target, then wrap around it.
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0D;
                server.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, slug.posX + (target.posX - slug.posX) * t,
                        slug.posY + 0.4D + (target.posY + target.height * 0.5D - slug.posY) * t,
                        slug.posZ + (target.posZ - slug.posZ) * t, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            double ring = target.width * 0.7D + 0.2D;
            for (int i = 0; i < 6; i++) {
                double angle = elapsed * 0.3D + i * Math.PI / 3.0D;
                server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, target.posX + Math.cos(angle) * ring,
                        target.posY + target.height * (0.2D + 0.6D * (i / 5.0D)), target.posZ + Math.sin(angle) * ring,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (elapsed < VenomConfig.royal.devourTicks) return;

        // The strike: bosses only take a fraction (no instant defeat).
        DEVOURS.remove(slug.getUniqueID());
        boolean boss = !target.isNonBoss();
        float damage = (float) VenomConfig.royal.devourDamage
                * (boss ? VenomConfig.royal.devourBossPercent / 100.0F : 1.0F);
        target.hurtResistantTime = 0;
        target.attackEntityFrom(DamageSource.causeMobDamage(slug), damage);
        slug.heal(slug.getMaxHealth() * VenomConfig.royal.devourHealPercent / 100.0F);
        BiomassHandler.add(owner, VenomConfig.royal.devourBiomass);
        world.playSound(null, target.posX, target.posY, target.posZ,
                ModSounds.SYMBIOTE_BOND, SoundCategory.HOSTILE, 1.2F, 0.4F);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, target.posX,
                    target.posY + target.height * 0.5D, target.posZ, 25,
                    target.width * 0.5D, target.height * 0.4D, target.width * 0.5D, 0.04D);
        }
    }
}
