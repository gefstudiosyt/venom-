package com.venommod.venom.logic;

import java.util.List;
import java.util.Random;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntitySymbioteSpike;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

public final class AbilityHandler {
    private static final Random RANDOM = new Random();

    private AbilityHandler() {}

    private static ISymbiote cap(EntityPlayer player) {
        return player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                ? player.getCapability(CapabilityHandler.SYMBIOTE, null) : null;
    }

    private static void say(EntityPlayer player, String message) {
        player.sendStatusMessage(new TextComponentString(message), true);
    }

    public static void handleKeyAction(EntityPlayer player, int action) {
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;
        switch (action) {
            case 0: toggleSuit(player, cap); break;
            case 1: useTendril(player); break;
            case 2: useSpikeBurst(player); break;
            case 3: useBiteHeal(player); break;
            case 4: MindControlHandler.controlNearest(player); break;
            case 5: MindControlHandler.askBondLevel(player); break;
            case 6: MindControlHandler.summonSlug(player); break;
            case 7: grapple(player); break;
            case 8: RoyalFusionHandler.fuse(player, player.isSneaking()); break;
            case 9: RoyalFusionHandler.cycleCommand(player); break;
            case 10: SpecialAbilities.cycle(player); break;
            case 11: SpecialAbilities.use(player); break;
            case 12: MutationHandler.press(player); break;
            default: break;
        }
    }

    private static void toggleSuit(EntityPlayer player, ISymbiote cap) {
        if (cap.getRetractCooldown() > 0) {
            int cost = VenomConfig.biomass.enabled ? VenomConfig.biomass.repairCost : 0;
            if (cost > 0 && BiomassHandler.spend(player, cost)) {
                cap.setRetractCooldown(0);
                say(player, "Biomass mends the suit.");
            } else {
                say(player, "The symbiote is too shaken to manifest." + (cost > 0 ? " (" + cost + " biomass would mend it)" : ""));
                return;
            }
        }
        if (cap.getPhase().ordinal() < 2) {
            say(player, "The bond is too young to form a suit (Phase 2).");
            return;
        }
        boolean on = !cap.isSuitActive();
        cap.setSuitActive(on);
        if (!on) player.removePotionEffect(MobEffects.NIGHT_VISION);
        CapabilityHandler.sync(player);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                on ? ModSounds.SYMBIOTE_BOND : ModSounds.SYMBIOTE_RETRACT, SoundCategory.PLAYERS, 1.0F, on ? 1.0F : 0.8F);
    }

    /** Checks suit, phase and cooldown, then starts the shared ability cooldown. */
    private static boolean begin(EntityPlayer player, int minPhase) {
        ISymbiote cap = cap(player);
        if (cap == null || !cap.isSuitActive()) return false;
        if (cap.getPhase().ordinal() < minPhase) {
            say(player, "Requires bond Phase " + minPhase + ".");
            return false;
        }
        if (cap.getAbilityCooldown() > 0) return false;
        cap.setAbilityCooldown(VenomConfig.abilities.cooldownTicks);
        CapabilityHandler.sync(player);
        return true;
    }

    public static void useTendril(EntityPlayer player) {
        if (player.world.isRemote || !begin(player, 3)) return;
        tendrilBurst(player);
    }

    /** Tendril AoE without suit or cooldown checks (also used by the Tendril Injector). */
    public static void tendrilBurst(EntityPlayer player) {
        if (player.world.isRemote) return;
        double mult = com.venommod.venom.logic.MutationHandler.tendrilMultiplier(player);
        double range = VenomConfig.abilities.tendrilRange * mult;
        List<EntityLivingBase> list = player.world.getEntitiesWithinAABB(
                EntityLivingBase.class, player.getEntityBoundingBox().grow(range));
        for (EntityLivingBase target : list) {
            if (target == player || !target.isEntityAlive() || ThrallHelper.isHiveMember(target)) continue;
            target.attackEntityFrom(DamageSource.causePlayerDamage(player), (float) (VenomConfig.abilities.tendrilDamage * mult));
            target.knockBack(player, 0.6F, player.posX - target.posX, player.posZ - target.posZ);
        }
        if (player.world instanceof WorldServer) {
            ((WorldServer) player.world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, player.posX,
                    player.posY + 1.0D, player.posZ, 30, range * 0.4D, 0.5D, range * 0.4D, 0.02D);
        }
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 0.6F);
    }

    public static void useSpikeBurst(EntityPlayer player) {
        if (player.world.isRemote || !begin(player, 3)) return;
        Vec3d look = player.getLookVec();
        for (int i = 0; i < VenomConfig.abilities.spikeCount; i++) {
            EntitySymbioteSpike spike = new EntitySymbioteSpike(player.world, player);
            spike.setPosition(player.posX, player.posY + player.getEyeHeight() - 0.15D, player.posZ);
            double spread = 0.18D;
            spike.shoot(look.x + (RANDOM.nextDouble() - 0.5D) * spread,
                    look.y + (RANDOM.nextDouble() - 0.5D) * spread,
                    look.z + (RANDOM.nextDouble() - 0.5D) * spread, 1.5F, 1.0F);
            player.world.spawnEntity(spike);
        }
    }

    public static void useBiteHeal(EntityPlayer player) {
        if (player.world.isRemote) return;
        EntityLivingBase nearest = null;
        double best = 16.0D;
        for (EntityLivingBase entity : player.world.getEntitiesWithinAABB(
                EntityLivingBase.class, player.getEntityBoundingBox().grow(4.0D))) {
            if (entity != player && entity.isEntityAlive() && !ThrallHelper.isHiveMember(entity)
                    && player.getDistanceSq(entity) < best) {
                best = player.getDistanceSq(entity);
                nearest = entity;
            }
        }
        if (nearest == null) {
            say(player, "Nothing close enough to bite.");
            return;
        }
        if (!begin(player, 3)) return;
        nearest.attackEntityFrom(DamageSource.causePlayerDamage(player), 3.0F);
        player.heal((float) VenomConfig.abilities.biteHeal);
        HungerHandler.feed(player, VenomConfig.hunger.biteRelief);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 1.0F, 0.5F);
    }

    /** Fires a tendril at the block you are looking at and yanks you toward it. */
    public static void grapple(EntityPlayer player) {
        if (player.world.isRemote) return;
        ISymbiote cap = cap(player);
        if (cap == null || !cap.isSuitActive() || cap.getPhase().ordinal() < 2) {
            say(player, "Grappling needs the suit (Phase 2).");
            return;
        }
        double range = VenomConfig.abilities.grappleRange;
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        RayTraceResult hit = player.world.rayTraceBlocks(eye,
                eye.add(look.x * range, look.y * range, look.z * range), false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            say(player, "No anchor in range.");
            return;
        }
        Vec3d dir = hit.hitVec.subtract(eye);
        double len = dir.length();
        if (len < 1.5D || !begin(player, 2)) return;
        Vec3d n = dir.scale(1.0D / len);
        double pull = Math.min(2.2D, 0.6D + len * 0.07D);
        player.motionX = n.x * pull;
        player.motionY = n.y * pull + 0.25D;
        player.motionZ = n.z * pull;
        player.velocityChanged = true;
        player.fallDistance = 0.0F;
        if (player.world instanceof WorldServer) {
            WorldServer ws = (WorldServer) player.world;
            for (double d = 0.0D; d < len; d += 1.0D) {
                ws.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, eye.x + n.x * d, eye.y + n.y * d - 0.2D,
                        eye.z + n.z * d, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.PLAYERS, 1.0F, 0.7F);
    }
}
