package com.venommod.venom.client.render;

import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbioteSlug;
import com.venommod.venom.entity.EntitySymbioteSpawn;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** Nest spawn use the slug model with the violet level-2 skin so they read as hostile. */
public class RenderSymbioteSpawn extends RenderLiving<EntitySymbioteSpawn> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Reference.MOD_ID, "textures/entity/slug_level_2.png");

    public RenderSymbioteSpawn(RenderManager manager) {
        super(manager, new ModelSymbioteSlug(), 0.2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySymbioteSpawn entity) {
        return TEXTURE;
    }
}
