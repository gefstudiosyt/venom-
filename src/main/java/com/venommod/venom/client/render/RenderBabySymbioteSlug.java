package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbioteSlug;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderBabySymbioteSlug extends RenderLiving<EntityBabySymbioteSlug> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Reference.MOD_ID, "textures/entity/symbiote_slug.png");

    public RenderBabySymbioteSlug(RenderManager manager) {
        super(manager, new ModelSymbioteSlug(), 0.08F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBabySymbioteSlug entity) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityBabySymbioteSlug entity, float partialTickTime) {
        GlStateManager.scale(0.62F, 0.62F, 0.62F);
    }
}
