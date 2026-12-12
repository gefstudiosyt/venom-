package com.venommod.venom.client;

import java.util.Random;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.client.particle.ParticleSymbiote;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.entity.EntitySymbiote;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ClientEventHandler {
    @SubscribeEvent
    public void wallClimb(LivingEvent.LivingUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || event.getEntityLiving() != mc.player || !mc.player.world.isRemote) return;
        if (!KeyBindings.CLIMB.isKeyDown() || !mc.player.collidedHorizontally
                || !mc.player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;

        ISymbiote cap = mc.player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.isSuitActive()) {
            mc.player.motionY = Math.max(mc.player.motionY, 0.18D);
            mc.player.fallDistance = 0F;
        }
    }

    /** Black/white symbiote wisps around the suited local player, free symbiotes and sluglings. */
    @SubscribeEvent
    public void particles(LivingEvent.LivingUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase entity = event.getEntityLiving();
        if (mc.world == null || !entity.world.isRemote || mc.isGamePaused() || entity.ticksExisted % 3 != 0) return;

        boolean emit = entity instanceof EntitySymbiote || entity instanceof EntityBabySymbioteSlug;
        if (entity == mc.player && mc.player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            emit = mc.player.getCapability(CapabilityHandler.SYMBIOTE, null).isSuitActive();
        }
        if (!emit) return;

        Random r = entity.getRNG();
        double x = entity.posX + (r.nextDouble() - 0.5D) * entity.width;
        double y = entity.posY + r.nextDouble() * entity.height;
        double z = entity.posZ + (r.nextDouble() - 0.5D) * entity.width;
        mc.effectRenderer.addEffect(new ParticleSymbiote(entity.world, x, y, z,
                (r.nextDouble() - 0.5D) * 0.02D, 0.02D, (r.nextDouble() - 0.5D) * 0.02D, r.nextInt(6) == 0));
    }
}
