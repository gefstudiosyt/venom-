package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Symbiote Hunger: while the suit is on the symbiote grows hungry. Fed by kills and bites, it rewards a
 * well-fed host with strength; ignored, it weakens and finally gnaws at its host. Stored in the player's
 * persisted data, so it survives death, relogs and reloads.
 */
@Mod.EventBusSubscriber
public final class HungerHandler {
    private static final String KEY = "VenomHunger";

    private HungerHandler() {}

    private static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    public static float get(EntityPlayer player) {
        NBTTagCompound tag = data(player);
        return tag.hasKey(KEY) ? tag.getFloat(KEY) : 30.0F;
    }

    private static void set(EntityPlayer player, float value) {
        data(player).setFloat(KEY, Math.max(0.0F, Math.min(100.0F, value)));
    }

    public static void feed(EntityPlayer player, float amount) {
        if (player.world.isRemote || !VenomConfig.hunger.enabled) return;
        set(player, get(player) - amount);
    }

    public static String statusText(EntityPlayer player) {
        if (!VenomConfig.hunger.enabled) return "";
        float h = get(player);
        String mood = h >= 80.0F ? "We are STARVING." : h >= 60.0F ? "We are hungry." : h <= 15.0F ? "We are well fed and strong." : "We are content.";
        return mood + " (hunger " + Math.round(h) + "/100)";
    }

    private static boolean active(EntityPlayer player, ISymbiote cap) {
        return cap != null && cap.isSuitActive() && cap.getType() != SymbioteType.NONE && cap.getPhase().ordinal() >= 3;
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || !VenomConfig.hunger.enabled || player.ticksExisted % 20 != 13) return;
        if (player.isCreative() || player.isSpectator() || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (!active(player, cap)) return;

        float h = get(player) + (float) (VenomConfig.hunger.gainPerMinute / 60.0D);
        set(player, h);
        h = get(player);

        if (h <= 15.0F) {
            player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, 0, true, false));
        }
        if (h >= 60.0F && player.ticksExisted % 400 == 13) {
            DialogueHandler.say(player, DialogueHandler.Trigger.HUNGRY, false);
        }
        if (h >= 80.0F) {
            player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, true, false));
        }
        if (h >= 100.0F && VenomConfig.hunger.gnawDamage > 0 && player.ticksExisted % 100 == 13
                && player.getHealth() > 6.0F) {
            player.attackEntityFrom(DamageSource.MAGIC, (float) VenomConfig.hunger.gnawDamage);
            player.sendStatusMessage(new TextComponentString("\u00a74WE STARVE! FEED US!"), true);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        Entity source = event.getSource().getTrueSource();
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || !(source instanceof EntityPlayer) || victim == source) return;
        EntityPlayer player = (EntityPlayer) source;
        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                || !active(player, player.getCapability(CapabilityHandler.SYMBIOTE, null))) return;
        float amount = Math.max(3.0F, Math.min(20.0F, victim.getMaxHealth() / 2.0F));
        feed(player, amount * VenomConfig.hunger.killReliefPercent / 100.0F);
    }
}
