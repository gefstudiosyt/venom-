package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.AbstractSkeleton;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Devoured Traits: a suited Phase 6+ host that kills a creature remembers it for a while. Each creature
 * leaves its own trait: the spider's speed and sight, the blaze's fire, the creeper's blast skin,
 * the enderman's evasion, the slime's bounce, the zombie's endurance and the skeleton's bone.
 */
@Mod.EventBusSubscriber
public final class TraitHandler {
    private static final String TRAIT = "VenomTrait";
    private static final String UNTIL = "VenomTraitUntil";
    private static final String[] NAMES = {"", "spider", "blaze", "creeper", "enderman", "slime", "zombie", "skeleton"};

    private TraitHandler() {}

    private static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** The trait the player currently carries (0 = none), only while suited. */
    public static int current(EntityPlayer player) {
        if (!VenomConfig.traits.enabled || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return 0;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (!cap.isSuitActive() || cap.getType() == SymbioteType.NONE) return 0;
        NBTTagCompound tag = data(player);
        if (player.world.getTotalWorldTime() > tag.getLong(UNTIL)) return 0;
        return tag.getInteger(TRAIT);
    }

    public static String statusText(EntityPlayer player) {
        int trait = current(player);
        if (trait == 0) return "";
        long left = Math.max(0L, data(player).getLong(UNTIL) - player.world.getTotalWorldTime()) / 20L;
        return "We remember the " + NAMES[trait] + " (" + left + "s).";
    }

    private static int traitOf(EntityLivingBase victim) {
        if (victim instanceof EntitySpider) return 1;
        if (victim instanceof EntityBlaze) return 2;
        if (victim instanceof EntityCreeper) return 3;
        if (victim instanceof EntityEnderman) return 4;
        if (victim instanceof EntitySlime) return 5;
        if (victim instanceof EntityZombie) return 6;
        if (victim instanceof AbstractSkeleton) return 7;
        return 0;
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        Entity source = event.getSource().getTrueSource();
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || !VenomConfig.traits.enabled || !(source instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) source;
        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (!cap.isSuitActive() || cap.getType() == SymbioteType.NONE
                || cap.getPhase().ordinal() < VenomConfig.traits.minPhase) return;
        int trait = traitOf(victim);
        if (trait == 0) return;
        NBTTagCompound tag = data(player);
        tag.setInteger(TRAIT, trait);
        tag.setLong(UNTIL, player.world.getTotalWorldTime() + VenomConfig.traits.durationTicks);
        player.sendStatusMessage(new TextComponentString("\u00a75We remember the " + NAMES[trait] + "."), true);
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.ticksExisted % 20 != 17) return;
        int trait = current(player);
        switch (trait) {
            case 1:
                player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 1, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 60, 1, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 260, 0, true, false));
                break;
            case 2:
                player.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
                break;
            case 4:
                player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
                break;
            case 5:
                player.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 60, 2, true, false));
                break;
            case 6:
                player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 60, 0, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 0, true, false));
                break;
            case 7:
                player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, 0, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
                break;
            default:
                break;
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.getEntityLiving().world.isRemote) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        int trait = current(player);
        if (trait == 0) return;
        DamageSource source = event.getSource();
        Entity attacker = source.getTrueSource();
        if (trait == 2 && attacker instanceof EntityLivingBase && attacker != player && source.getImmediateSource() == attacker) {
            attacker.setFire(5);                                           // the blaze's heat lashes back
        } else if (trait == 3 && source.isExplosion()) {
            event.setCanceled(true);                                       // the creeper's blast skin
        } else if (trait == 4 && attacker != null && player.world.rand.nextInt(100) < 25) {
            event.setCanceled(true);                                       // the enderman slips away
        } else if (trait == 5 && source == DamageSource.FALL) {
            event.setCanceled(true);                                       // the slime bounces
        } else if (trait == 7 && source.isProjectile() && player.world.rand.nextInt(100) < 60) {
            event.setCanceled(true);                                       // arrows glance off bone
        }
    }
}
