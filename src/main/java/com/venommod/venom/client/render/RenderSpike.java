package com.venommod.venom.client.render;

import com.venommod.venom.entity.EntitySymbioteSpike;
import net.minecraft.client.renderer.entity.RenderManager;

/** Renders spikes as forward-facing symbiote darts with a layered spear head. */
public class RenderSpike extends RenderSymbioteProjectile<EntitySymbioteSpike> {
    public RenderSpike(RenderManager manager) {
        super(manager, true, "textures/entity/spike.png");
    }
}
