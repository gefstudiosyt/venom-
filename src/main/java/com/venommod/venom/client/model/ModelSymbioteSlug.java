package com.venommod.venom.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Gelatinous blob: three stacked layers that wobble, a pair of glowing eyes and little drips. */
public class ModelSymbioteSlug extends ModelBase {
    /** Y of the top surface of the blob while resting (model units). */
    protected static final float TOP_Y = 10.0F;

    private final ModelRenderer base;
    private final ModelRenderer middle;
    private final ModelRenderer top;
    private final ModelRenderer leftEye;
    private final ModelRenderer rightEye;
    private final ModelRenderer[] drips = new ModelRenderer[3];

    public ModelSymbioteSlug() {
        textureWidth = 64;
        textureHeight = 32;

        base = new ModelRenderer(this, 0, 0);
        base.setRotationPoint(0.0F, 0.0F, 0.0F);
        base.addBox(-5.0F, 14.0F, -5.0F, 10, 3, 10, 0.0F);

        middle = new ModelRenderer(this, 0, 17);
        middle.setRotationPoint(0.0F, 0.0F, 0.0F);
        middle.addBox(-4.0F, 12.0F, -4.0F, 8, 2, 8, 0.0F);

        top = new ModelRenderer(this, 38, 10);
        top.setRotationPoint(0.0F, 0.0F, 0.0F);
        top.addBox(-2.5F, TOP_Y, -2.5F, 5, 2, 5, 0.0F);

        leftEye = new ModelRenderer(this, 54, 0);
        leftEye.setRotationPoint(-1.6F, 12.2F, -4.0F);
        leftEye.addBox(-0.5F, -0.5F, -0.7F, 1, 1, 1, 0.0F);

        rightEye = new ModelRenderer(this, 54, 0);
        rightEye.setRotationPoint(1.6F, 12.2F, -4.0F);
        rightEye.addBox(-0.5F, -0.5F, -0.7F, 1, 1, 1, 0.0F);

        // drips hang off the lower rim and stretch and shrink out of phase
        float[][] spots = {{-5.0F, 0.0F}, {5.0F, 1.5F}, {0.0F, 5.0F}};
        for (int i = 0; i < drips.length; i++) {
            ModelRenderer drip = new ModelRenderer(this, 48, 0);
            drip.setRotationPoint(spots[i][0], 15.5F, spots[i][1]);
            drip.addBox(-0.5F, 0.0F, -0.5F, 1, 1, 1, 0.0F);
            drips[i] = drip;
        }
    }

    /** Vertical wobble of the upper layers, roughly -1..1; shared with the evolved extras. */
    protected static float wobble(float ageInTicks, float limbSwing, float limbSwingAmount) {
        float idle = (float) Math.sin(ageInTicks * 0.12F) * 0.35F;
        float move = (float) Math.sin(limbSwing * 0.9F) * Math.min(1.0F, limbSwingAmount * 2.0F);
        return idle + move * 0.65F;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        base.render(scale);
        middle.render(scale);
        top.render(scale);
        leftEye.render(scale);
        rightEye.render(scale);
        for (ModelRenderer drip : drips) {
            drip.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scaleFactor, Entity entity) {
        float w = wobble(ageInTicks, limbSwing, limbSwingAmount);
        // squash and stretch: upper layers rise when the blob stretches and sink when it squashes
        middle.rotationPointY = -w * 0.3F;
        top.rotationPointY = -w * 0.7F;
        top.rotateAngleY = netHeadYaw * 0.01F;
        float lean = (float) Math.sin(limbSwing * 0.9F) * Math.min(1.0F, limbSwingAmount * 2.0F) * 0.06F;
        top.rotateAngleZ = lean;
        middle.rotateAngleZ = lean * 0.5F;
        float eyeY = 12.2F - w * 0.4F;
        leftEye.rotationPointY = eyeY;
        rightEye.rotationPointY = eyeY;
        for (int i = 0; i < drips.length; i++) {
            float s = (float) Math.sin(ageInTicks * 0.1F + i * 2.1F);
            drips[i].rotationPointY = 15.5F + s * 0.25F;
            drips[i].rotateAngleX = s * 0.2F;
        }
    }
}
