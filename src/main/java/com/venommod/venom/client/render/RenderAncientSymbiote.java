package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelAncientSymbiote;
import com.venommod.venom.entity.EntityAncientSymbiote;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** The boss has a different body and skin in each of its five phases. */
public class RenderAncientSymbiote extends RenderLiving<EntityAncientSymbiote> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[5];

    static {
        for (int i = 0; i < 5; i++) {
            TEXTURES[i] = new ResourceLocation(Reference.MOD_ID, "textures/entity/ancient_p" + (i + 1) + ".png");
        }
    }

    private final ModelAncientSymbiote model;

    public RenderAncientSymbiote(RenderManager manager) {
        super(manager, new ModelAncientSymbiote(), 1.0F);
        this.model = (ModelAncientSymbiote) this.mainModel;
    }

    @Override
    protected void preRenderCallback(EntityAncientSymbiote entity, float partialTicks) {
        int phase = entity.getPhase();
        model.phase = phase;
        this.shadowSize = 0.6F + 0.25F * phase;
        float s = EntityAncientSymbiote.modelScale(phase);
        GlStateManager.scale(s, s, s);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAncientSymbiote entity) {
        return TEXTURES[Math.max(1, Math.min(5, entity.getPhase())) - 1];
    }
}
