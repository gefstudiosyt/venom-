package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelAncientSymbiote;
import com.venommod.venom.entity.EntityCorruptedSymbiote;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** The Corrupted Symbiote wears the third boss body in a sickly crimson. */
public class RenderCorruptedSymbiote extends RenderLiving<EntityCorruptedSymbiote> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(Reference.MOD_ID, "textures/entity/corrupted.png");
    private final ModelAncientSymbiote model;

    public RenderCorruptedSymbiote(RenderManager manager) {
        super(manager, new ModelAncientSymbiote(), 0.7F);
        this.model = (ModelAncientSymbiote) this.mainModel;
    }

    @Override
    protected void preRenderCallback(EntityCorruptedSymbiote entity, float partialTicks) {
        model.phase = 3;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityCorruptedSymbiote entity) {
        return TEXTURE;
    }
}
