package com.venommod.venom.client;

import java.util.Map;
import java.util.WeakHashMap;

import com.venommod.venom.client.particle.ParticleSymbiote;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Client-side transformation progress of each player's suit (0 = off, 1 = fully formed).
 * Forming runs arms, torso, legs, head, eyes; retracting runs the same steps backwards.
 */
public final class SuitTransform {
    /** Ticks for a full transformation. */
    public static final int DURATION = 36;

    private static final class State {
        float progress;
        int lastTick = Integer.MIN_VALUE;
        boolean initialised;
    }

    private static final Map<EntityPlayer, State> STATES = new WeakHashMap<EntityPlayer, State>();

    private SuitTransform() {}

    /** Advances (at most once per game tick) and returns the player's progress for this frame. */
    public static float update(EntityPlayer player, boolean suitOn) {
        State state = STATES.get(player);
        if (state == null) {
            state = new State();
            STATES.put(player, state);
        }
        if (!state.initialised) {                     // first time we see this player: no animation
            state.progress = suitOn ? 1.0F : 0.0F;
            state.initialised = true;
            state.lastTick = player.ticksExisted;
            return state.progress;
        }
        if (state.lastTick != player.ticksExisted) {
            state.lastTick = player.ticksExisted;
            float step = 1.0F / DURATION;
            float before = state.progress;
            state.progress = suitOn ? Math.min(1.0F, state.progress + step) : Math.max(0.0F, state.progress - step);
            if (state.progress != before && state.progress > 0.0F && state.progress < 1.0F) particles(player, state.progress);
        }
        return state.progress;
    }

    /** True while there is still something to draw even though the suit is switched off. */
    public static boolean visible(float progress) {
        return progress > 0.0F;
    }

    private static void particles(EntityPlayer player, float progress) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.isGamePaused()) return;
        // the wave of symbiote climbs from the legs-up body regions in step with the reveal
        double y = player.posY + progress * 1.8D;
        for (int i = 0; i < 3; i++) {
            double angle = player.getRNG().nextDouble() * Math.PI * 2.0D;
            double x = player.posX + Math.cos(angle) * 0.45D;
            double z = player.posZ + Math.sin(angle) * 0.45D;
            mc.effectRenderer.addEffect(new ParticleSymbiote(mc.world, x, y, z,
                    -Math.cos(angle) * 0.03D, 0.02D, -Math.sin(angle) * 0.03D, player.getRNG().nextInt(6) == 0));
        }
    }
}
