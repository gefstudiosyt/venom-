package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbioteSlug;
import com.venommod.venom.entity.EntitySymbioteSlug;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderSymbioteSlug extends RenderLiving<EntitySymbioteSlug> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Reference.MOD_ID, "textures/entity/symbiote_slug.png");

    public RenderSymbioteSlug(RenderManager manager) {
        super(manager, new ModelSymbioteSlug(), 0.12F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySymbioteSlug entity) {
        return TEXTURE;
    }
}
