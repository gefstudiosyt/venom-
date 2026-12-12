package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbioteSlug;
import com.venommod.venom.client.model.ModelSymbioteSlugEvolved;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** Renders the four slug levels, each with its own model and texture. */
public class RenderBabySymbioteSlug extends RenderLiving<EntityBabySymbioteSlug> {
    private static final ResourceLocation[] TEXTURES = {
        new ResourceLocation(Reference.MOD_ID, "textures/entity/slug_level_1.png"),
        new ResourceLocation(Reference.MOD_ID, "textures/entity/slug_level_2.png"),
        new ResourceLocation(Reference.MOD_ID, "textures/entity/slug_level_3.png"),
        new ResourceLocation(Reference.MOD_ID, "textures/entity/slug_level_4.png")
    };
    private static final float[] SCALE = {0.62F, 0.85F, 1.2F, 1.75F};

    private final ModelBase[] models;

    public RenderBabySymbioteSlug(RenderManager manager) {
        super(manager, new ModelSymbioteSlug(), 0.08F);
        models = new ModelBase[] {
            mainModel,
            new ModelSymbioteSlugEvolved(2),
            new ModelSymbioteSlugEvolved(3),
            new ModelSymbioteSlugEvolved(4)
        };
    }

    private static int index(EntityBabySymbioteSlug entity) {
        return Math.max(1, Math.min(4, entity.getLevel())) - 1;
    }

    @Override
    public void doRender(EntityBabySymbioteSlug entity, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        int i = index(entity);
        mainModel = models[i];
        shadowSize = 0.08F * SCALE[i] / SCALE[0] * 1.2F;
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBabySymbioteSlug entity) {
        return TEXTURES[index(entity)];
    }

    @Override
    protected void preRenderCallback(EntityBabySymbioteSlug entity, float partialTickTime) {
        float scale = SCALE[index(entity)];
        GlStateManager.scale(scale, scale, scale);
        // Lower the body so the slug crawls on the ground instead of hovering above it.
        GlStateManager.translate(0.0F, 0.44F, 0.0F);
    }
}
