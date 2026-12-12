package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Passive perks and quirks of the rare symbiote types (Phase 2+, checked once per second). */
@Mod.EventBusSubscriber
public final class SymbiotePerks {
    private SymbiotePerks() {}

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.ticksExisted % 20 != 0
                || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getPhase().ordinal() < 2) return;

        SymbioteType type = cap.getType();
        boolean suit = cap.isSuitActive();
        if (type == SymbioteType.AZURE) {
            player.addPotionEffect(new PotionEffect(MobEffects.WATER_BREATHING, 60, 0, true, false));
        } else if (type == SymbioteType.VERDANT) {
            BlockPos pos = new BlockPos(player.posX, player.posY + 1.0D, player.posZ);
            if (player.world.isDaytime() && player.world.canSeeSky(pos)) {
                player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 60, 0, true, false));
            }
        } else if (type == SymbioteType.VOLT) {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
            if (suit) player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 60, 0, true, false));
            if (suit && player.isInWater()) {
                WeaknessHandler.forceRetract(player, "Water shorts out the symbiote!");
            }
        } else if (type == SymbioteType.PHANTOM) {
            if (suit && player.isSneaking() && cap.getPhase().ordinal() >= 3) {
                player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 40, 0, true, false));
            }
        }
    }
}
