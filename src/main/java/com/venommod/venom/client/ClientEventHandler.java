package com.venommod.venom.client;

import java.util.Random;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.client.particle.ParticleSymbiote;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.entity.EntitySymbiote;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import com.venommod.venom.capability.SymbioteType;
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

    // ---- Bonding animation: the symbiote pours into the player (local view) ----
    private static final int BOND_ANIM_TICKS = 70;
    private SymbioteType lastType = null;
    private int bondAnim = 0;

    @SubscribeEvent
    public void bondTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null || !mc.player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            lastType = null;
            bondAnim = 0;
            return;
        }
        if (mc.isGamePaused()) return;
        SymbioteType now = mc.player.getCapability(CapabilityHandler.SYMBIOTE, null).getType();
        if (lastType == SymbioteType.NONE && now != SymbioteType.NONE) bondAnim = BOND_ANIM_TICKS;
        lastType = now;
        if (bondAnim <= 0) return;
        bondAnim--;

        // black tendrils spiral in towards the chest and then burst outwards
        Random r = mc.player.getRNG();
        double progress = 1.0D - bondAnim / (double) BOND_ANIM_TICKS;
        for (int i = 0; i < 4; i++) {
            double angle = r.nextDouble() * Math.PI * 2.0D + bondAnim * 0.35D;
            double dist = (1.0D - progress) * 2.2D + 0.2D;
            double x = mc.player.posX + Math.cos(angle) * dist;
            double z = mc.player.posZ + Math.sin(angle) * dist;
            double y = mc.player.posY + 0.2D + r.nextDouble() * 1.6D;
            double vx = (mc.player.posX - x) * 0.08D;
            double vz = (mc.player.posZ - z) * 0.08D;
            mc.effectRenderer.addEffect(new ParticleSymbiote(mc.world, x, y, z, vx, 0.01D, vz, r.nextInt(5) == 0));
        }
    }

    @SubscribeEvent
    public void bondOverlay(RenderGameOverlayEvent.Post event) {
        if (bondAnim <= 0 || event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        ScaledResolution res = event.getResolution();
        int w = res.getScaledWidth();
        int h = res.getScaledHeight();
        float t = 1.0F - bondAnim / (float) BOND_ANIM_TICKS;      // 0 -> 1
        // creeping darkness grows from the edges, peaks at ~60%, then recedes
        float reach = t < 0.6F ? t / 0.6F : 1.0F - (t - 0.6F) / 0.4F;
        reach = Math.max(0.0F, Math.min(1.0F, reach));
        int steps = 14;
        for (int i = 0; i < steps; i++) {
            float k = i / (float) steps;
            int alpha = (int) (200 * reach * (1.0F - k));
            if (alpha <= 0) continue;
            int color = alpha << 24;
            int ix = (int) (w * 0.5F * k * 0.9F);
            int iy = (int) (h * 0.5F * k * 0.9F);
            Gui.drawRect(0, 0, w, iy + 1, color);
            Gui.drawRect(0, h - iy - 1, w, h, color);
            Gui.drawRect(0, 0, ix + 1, h, color);
            Gui.drawRect(w - ix - 1, 0, w, h, color);
        }
    }
}
