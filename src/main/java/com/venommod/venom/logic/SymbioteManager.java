package com.venommod.venom.logic;

import com.venommod.venom.capability.BondPhase;
import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber
public class SymbioteManager {
    private static final String[] WHISPERS = {
        "...we are hungry...", "...they cannot hear us...", "...let us eat...",
        "...together we are strong...", "...do you feel it? the hunt calls..."
    };

    /** Starts a bond (Phase 1) if the player is unbonded. Server side only. */
    public static boolean bond(EntityPlayer player, SymbioteType type) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return false;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() != SymbioteType.NONE) return false;
        cap.setType(type == null || type == SymbioteType.NONE ? SymbioteType.VENOM : type);
        cap.setPhase(BondPhase.PHASE_1);
        cap.setBondTicks(0);
        cap.setSuitActive(false);
        cap.setBiomass(VenomConfig.biomass.enabled ? VenomConfig.biomass.startingBiomass : 0);
        CapabilityHandler.sync(player);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                ModSounds.SYMBIOTE_BOND, SoundCategory.PLAYERS, 1.0F, 1.0F);
        player.sendStatusMessage(new TextComponentString("The symbiote bonds with you."), true);
        if (player.world instanceof net.minecraft.world.WorldServer) {
            net.minecraft.world.WorldServer ws = (net.minecraft.world.WorldServer) player.world;
            ws.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_LARGE, player.posX, player.posY + 1.0D,
                    player.posZ, 40, 0.5D, 0.7D, 0.5D, 0.04D);
            ws.spawnParticle(net.minecraft.util.EnumParticleTypes.SPELL_WITCH, player.posX, player.posY + 1.0D,
                    player.posZ, 30, 0.4D, 0.7D, 0.4D, 0.1D);
        }
        return true;
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;

        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getAbilityCooldown() > 0) cap.setAbilityCooldown(cap.getAbilityCooldown() - 1);
        if (cap.getMindControlCooldown() > 0) cap.setMindControlCooldown(cap.getMindControlCooldown() - 1);
        if (cap.getRetractCooldown() > 0) cap.setRetractCooldown(cap.getRetractCooldown() - 1);
        if (cap.getType() == SymbioteType.NONE) return;

        cap.setBondTicks(cap.getBondTicks() + 1);
        BondPhase oldPhase = cap.getPhase();
        BondPhase earnedPhase = BondProgression.phaseForTicks(cap.getBondTicks());
        if (earnedPhase.ordinal() > cap.getPhase().ordinal()) {
            cap.setPhase(earnedPhase);
        }

        int level = cap.getPhase().ordinal();
        if (player.ticksExisted % 20 == 0) {
            // The parasite always feeds; an active suit feeds much harder.
            double drain = VenomConfig.bond.exhaustionPerSecond * (cap.isSuitActive() ? 1.5D : 0.5D);
            player.addExhaustion((float) drain);
        }

        if (level >= 3 && cap.isSuitActive() && player.ticksExisted % VenomConfig.bond.regenIntervalTicks == 0) {
            player.heal(1.0F);
        }
        if (player.ticksExisted % 80 == 0 && cap.isSuitActive()) {
            if (level >= 2) player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 240, 0, true, false));
            if (level >= 4) player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 100, 0, true, false));
            if (level >= 6) player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 100, 0, true, false));
            if (level >= 8) player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 100, 0, true, false));
            if (level >= 10) player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 0, true, false));
        }

        if (oldPhase != cap.getPhase()) {
            player.sendMessage(new TextComponentString("§5[Venom] §fBond evolved to Phase "
                    + cap.getPhase().ordinal() + " / 10."));
            DialogueHandler.say(player, DialogueHandler.Trigger.PHASE_UP, true);
            player.world.playSound(null, player.posX, player.posY, player.posZ,
                    ModSounds.SYMBIOTE_BOND, SoundCategory.PLAYERS, 1.0F, 0.7F);
        }

        if (oldPhase != cap.getPhase() || player.ticksExisted % 40 == 0) {
            CapabilityHandler.sync(player);
        }

        if (VenomConfig.bond.whispers && player.ticksExisted > 0
                && player.ticksExisted % VenomConfig.bond.whisperIntervalTicks == 0) {
            player.sendStatusMessage(new TextComponentString(WHISPERS[player.getRNG().nextInt(WHISPERS.length)]), true);
            player.world.playSound(null, player.posX, player.posY, player.posZ,
                    ModSounds.SYMBIOTE_WHISPER, SoundCategory.AMBIENT, 0.6F, 0.5F);
        }
    }

    /** A manifested suit (Phase 2+) absorbs all fall damage. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() != SymbioteType.NONE && cap.isSuitActive() && cap.getPhase().ordinal() >= 2) {
            event.setCanceled(true);
        }
    }
}
