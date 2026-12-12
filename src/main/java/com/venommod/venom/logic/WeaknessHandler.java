package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Fire and loud sounds force the suit to retract. */
@Mod.EventBusSubscriber
public class WeaknessHandler {

    public static void forceRetract(EntityPlayer player, String message) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == SymbioteType.NONE || !cap.isSuitActive()) return;
        cap.setSuitActive(false);
        cap.setRetractCooldown(VenomConfig.weakness.retractLockTicks);
        player.removePotionEffect(MobEffects.NIGHT_VISION);
        CapabilityHandler.sync(player);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                ModSounds.SYMBIOTE_RETRACT, SoundCategory.PLAYERS, 1.0F, 0.8F);
        if (player.world instanceof WorldServer) {
            ((WorldServer) player.world).spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                    player.posX, player.posY + 1.0D, player.posZ, 20, 0.4D, 0.7D, 0.4D, 0.02D);
        }
        player.sendStatusMessage(new TextComponentString(message), true);
    }

    public static void retractNear(World world, double x, double y, double z, double radius, String message) {
        if (world.isRemote) return;
        double reach = radius * 2.0D; // Phantom hosts hear twice as far
        AxisAlignedBB box = new AxisAlignedBB(x - reach, y - reach, z - reach, x + reach, y + reach, z + reach);
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, box)) {
            double r = radius;
            if (player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                    && player.getCapability(CapabilityHandler.SYMBIOTE, null).getType() == SymbioteType.PHANTOM) {
                r = reach;
            }
            if (player.getDistanceSq(x, y, z) <= r * r) forceRetract(player, message);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == SymbioteType.NONE || !event.getSource().isFireDamage()) return;
        if (cap.getPhase().ordinal() >= 2) {
            event.setAmount(event.getAmount() * (float) VenomConfig.weakness.fireDamageMultiplier
                    * cap.getType().getFireFactor());
        }
        if (VenomConfig.weakness.fireRetractsSuit) {
            forceRetract(player, "The symbiote recoils from the fire!");
        }
    }

    @SubscribeEvent
    public static void onNote(NoteBlockEvent.Play event) {
        retractNear(event.getWorld(), event.getPos().getX() + 0.5D, event.getPos().getY() + 0.5D,
                event.getPos().getZ() + 0.5D, VenomConfig.weakness.soundRadius,
                "The symbiote shrieks at the sound!");
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        Vec3d at = event.getExplosion().getPosition();
        retractNear(event.getWorld(), at.x, at.y, at.z, VenomConfig.weakness.soundRadius,
                "The blast tears the symbiote loose!");
    }

    @SubscribeEvent
    public static void onLightning(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof EntityLightningBolt) {
            retractNear(event.getWorld(), event.getEntity().posX, event.getEntity().posY, event.getEntity().posZ,
                    VenomConfig.weakness.soundRadius * 2.0D, "Thunder drives the symbiote back!");
        }
    }
}
