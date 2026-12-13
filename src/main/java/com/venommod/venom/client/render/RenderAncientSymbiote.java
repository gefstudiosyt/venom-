package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbiote;
import com.venommod.venom.entity.EntityAncientSymbiote;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** The boss is the standard symbiote body, drawn larger with every evolution phase, with its own texture. */
public class RenderAncientSymbiote extends RenderLiving<EntityAncientSymbiote> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Reference.MOD_ID, "textures/entity/ancient.png");

    public RenderAncientSymbiote(RenderManager manager) {
        super(manager, new ModelSymbiote(), 1.0F);
    }

    @Override
    protected void preRenderCallback(EntityAncientSymbiote entity, float partialTicks) {
        float s = EntityAncientSymbiote.modelScale(entity.getPhase());
        GlStateManager.scale(s, s, s);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAncientSymbiote entity) {
        return TEXTURE;
    }
}
