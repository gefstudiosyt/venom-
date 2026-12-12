package com.venommod.venom.client.render;

import com.venommod.venom.entity.EntityTendril;
import net.minecraft.client.renderer.entity.RenderManager;

/** Renders tendrils as dark, hooked symbiote lashes with visible side barbs. */
public class RenderTendril extends RenderSymbioteProjectile<EntityTendril> {
    public RenderTendril(RenderManager manager) {
        super(manager, false, "textures/entity/tendril.png");
    }
}
