package com.venommod.venom.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * Evolved slug body (levels 2-4): the normal slug plus side tendrils, and for levels 3 and 4
 * dorsal armour plates; the Royal Slug (level 4) also grows more tendrils and a crown of spikes.
 * The extras sample the carapace area of the level texture (u 34-63, v 16-31).
 */
public class ModelSymbioteSlugEvolved extends ModelSymbioteSlug {
    private final int level;
    private final ModelRenderer[] tendrils;
    private final ModelRenderer[] plates;
    private final ModelRenderer[] spikes;

    public ModelSymbioteSlugEvolved(int level) {
        super();
        this.level = level;

        int tendrilCount = level <= 2 ? 2 : level == 3 ? 4 : 6;
        tendrils = new ModelRenderer[tendrilCount];
        for (int i = 0; i < tendrilCount; i++) {
            boolean left = i % 2 == 0;
            ModelRenderer tendril = new ModelRenderer(this, 34, 16);
            tendril.setRotationPoint(left ? -4.6F : 4.6F, 15.5F, -3.0F + (i / 2) * 3.0F);
            tendril.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 5 + level, 0.0F);
            tendrils[i] = tendril;
        }

        int plateCount = level < 3 ? 0 : level == 3 ? 3 : 4;
        plates = new ModelRenderer[plateCount];
        for (int i = 0; i < plateCount; i++) {
            ModelRenderer plate = new ModelRenderer(this, 34, 16);
            plate.setRotationPoint(0.0F, TOP_Y + 0.2F - (level >= 4 ? 0.4F : 0.0F), -3.0F + i * 2.2F);
            plate.addBox(-2.0F, -1.0F, 0.0F, 4, 1, 2, 0.0F);
            plates[i] = plate;
        }

        int spikeCount = level >= 4 ? 3 : 0;
        spikes = new ModelRenderer[spikeCount];
        for (int i = 0; i < spikeCount; i++) {
            ModelRenderer spike = new ModelRenderer(this, 34, 16);
            spike.setRotationPoint(-1.5F + i * 1.5F, TOP_Y + 0.4F, -1.0F);
            spike.addBox(-0.5F, -3.0F - (i == 1 ? 1.0F : 0.0F), -0.5F, 1, 3, 1, 0.0F);
            spikes[i] = spike;
        }
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        super.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        for (int i = 0; i < tendrils.length; i++) {
            float side = i % 2 == 0 ? -1.0F : 1.0F;
            float sway = (float) Math.sin(ageInTicks * 0.12F + i * 1.3F);
            tendrils[i].rotateAngleY = side * (0.55F + 0.1F * (i / 2)) + sway * 0.3F;
            tendrils[i].rotateAngleX = -0.15F + (float) Math.cos(ageInTicks * 0.1F + i) * 0.12F;
            tendrils[i].render(scale);
        }
        float lift = -wobble(ageInTicks, limbSwing, limbSwingAmount) * 0.7F;
        for (ModelRenderer plate : plates) {
            plate.rotationPointY = TOP_Y + 0.2F - (level >= 4 ? 0.4F : 0.0F) + lift;
            plate.render(scale);
        }
        for (int i = 0; i < spikes.length; i++) {
            spikes[i].rotationPointY = TOP_Y + 0.4F + lift;
            spikes[i].rotateAngleZ = (i - 1) * 0.25F;
            spikes[i].render(scale);
        }
    }
}
