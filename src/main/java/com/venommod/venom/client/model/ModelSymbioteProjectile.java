package com.venommod.venom.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * Small, textured 3D meshes used by the tendril and spike projectile renderers.
 * The model's forward axis is -Z; the renderer rotates that axis into the
 * projectile's interpolated motion direction.
 */
public class ModelSymbioteProjectile extends ModelBase {
    private final ModelRenderer shaft;
    private final ModelRenderer tip;
    private final ModelRenderer[] barbs;
    private final ModelRenderer[] ridges;
    private final boolean spike;

    public ModelSymbioteProjectile(boolean spike) {
        this.spike = spike;
        this.textureWidth = 64;
        this.textureHeight = 32;

        shaft = new ModelRenderer(this, 0, 0);
        if (spike) {
            shaft.addBox(-1.0F, -1.0F, -7.0F, 2, 2, 16);
        } else {
            shaft.addBox(-1.0F, -1.0F, -6.0F, 2, 2, 13);
        }

        tip = new ModelRenderer(this, 24, 0);
        if (spike) {
            // Layered spear point: the forward end is narrow and visibly sharp.
            tip.addBox(-1.5F, -1.5F, -12.0F, 3, 3, 5);
            tip.addBox(-0.5F, -0.5F, -14.0F, 1, 1, 3);
        } else {
            // A hooked, claw-like end makes the tendril read differently from a dart.
            tip.addBox(-1.0F, -1.0F, -9.0F, 2, 2, 3);
            tip.addBox(-1.5F, -0.5F, -11.0F, 1, 1, 3);
        }

        if (spike) {
            barbs = new ModelRenderer[4];
            for (int i = 0; i < barbs.length; i++) {
                ModelRenderer barb = new ModelRenderer(this, 40 + (i % 2) * 8, 0);
                barb.setRotationPoint(0.0F, 0.0F, -3.0F + i * 2.5F);
                barb.addBox(-2.0F, -0.5F, -1.0F, 4, 1, 2);
                barb.rotateAngleY = (i % 2 == 0 ? -0.55F : 0.55F);
                barb.rotateAngleX = (i % 2 == 0 ? 0.28F : -0.28F);
                barbs[i] = barb;
            }
        } else {
            barbs = new ModelRenderer[5];
            for (int i = 0; i < barbs.length; i++) {
                ModelRenderer barb = new ModelRenderer(this, 40 + (i % 2) * 8, 8);
                barb.setRotationPoint(0.0F, 0.0F, -5.0F + i * 2.2F);
                barb.addBox(-1.0F, -0.5F, -1.5F, 2, 1, 3);
                barb.rotateAngleY = (i % 2 == 0 ? -0.75F : 0.75F);
                barb.rotateAngleX = (i % 2 == 0 ? 0.20F : -0.20F);
                barbs[i] = barb;
            }
        }

        ridges = new ModelRenderer[3];
        for (int i = 0; i < ridges.length; i++) {
            ModelRenderer ridge = new ModelRenderer(this, 24 + i * 8, 12);
            ridge.setRotationPoint(0.0F, 0.0F, -3.5F + i * 3.5F);
            ridge.addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1);
            ridge.rotateAngleZ = (i - 1) * 0.10F;
            ridges[i] = ridge;
        }
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount,
                       float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        shaft.render(scale);
        tip.render(scale);
        for (ModelRenderer barb : barbs) {
            barb.render(scale);
        }
        for (ModelRenderer ridge : ridges) {
            ridge.render(scale);
        }
    }

    public boolean isSpike() {
        return spike;
    }
}
