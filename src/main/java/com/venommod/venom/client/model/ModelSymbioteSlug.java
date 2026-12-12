package com.venommod.venom.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Low, tapered slug body with animated tail and sensory stalks. */
public class ModelSymbioteSlug extends ModelBase {
    private final ModelRenderer body;
    private final ModelRenderer mantle;
    private final ModelRenderer head;
    private final ModelRenderer tail;
    private final ModelRenderer leftStalk;
    private final ModelRenderer rightStalk;
    private final ModelRenderer leftEye;
    private final ModelRenderer rightEye;

    public ModelSymbioteSlug() {
        textureWidth = 64;
        textureHeight = 32;

        body = new ModelRenderer(this, 0, 0);
        body.setRotationPoint(0.0F, 0.0F, 0.0F);
        body.addBox(-3.5F, 14.0F, -5.0F, 7, 3, 10, 0.0F);

        mantle = new ModelRenderer(this, 0, 17);
        mantle.setRotationPoint(0.0F, 0.0F, 0.0F);
        mantle.addBox(-3.0F, 12.5F, -2.0F, 6, 3, 5, 0.0F);

        head = new ModelRenderer(this, 38, 0);
        head.setRotationPoint(0.0F, 0.0F, 0.0F);
        head.addBox(-2.5F, 14.0F, -7.0F, 5, 2, 3, 0.0F);

        tail = new ModelRenderer(this, 38, 10);
        tail.setRotationPoint(0.0F, 16.0F, 4.0F);
        tail.addBox(-1.5F, -0.5F, 0.0F, 3, 2, 3, 0.0F);

        leftStalk = new ModelRenderer(this, 48, 0);
        leftStalk.setRotationPoint(-1.45F, 14.0F, -6.5F);
        leftStalk.addBox(-0.45F, -2.0F, -0.4F, 1, 2, 1, 0.0F);

        rightStalk = new ModelRenderer(this, 48, 0);
        rightStalk.setRotationPoint(1.45F, 14.0F, -6.5F);
        rightStalk.addBox(-0.55F, -2.0F, -0.4F, 1, 2, 1, 0.0F);

        leftEye = new ModelRenderer(this, 54, 0);
        leftEye.setRotationPoint(-1.45F, 12.1F, -6.8F);
        leftEye.addBox(-0.55F, -0.45F, -0.65F, 1, 1, 1, 0.0F);

        rightEye = new ModelRenderer(this, 54, 0);
        rightEye.setRotationPoint(1.45F, 12.1F, -6.8F);
        rightEye.addBox(-0.45F, -0.45F, -0.65F, 1, 1, 1, 0.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        body.render(scale);
        mantle.render(scale);
        head.render(scale);
        tail.render(scale);
        leftStalk.render(scale);
        rightStalk.render(scale);
        leftEye.render(scale);
        rightEye.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scaleFactor, Entity entity) {
        float motion = Math.min(1.0F, limbSwingAmount * 2.0F);
        float wave = (float) Math.sin(limbSwing * 0.8F) * motion;
        tail.rotateAngleY = wave * 0.28F;
        mantle.rotateAngleY = wave * 0.08F;
        head.rotateAngleY = netHeadYaw * 0.012F;
        leftStalk.rotateAngleZ = (float) Math.sin(ageInTicks * 0.16F) * 0.08F;
        rightStalk.rotateAngleZ = -(float) Math.sin(ageInTicks * 0.16F + 0.8F) * 0.08F;
        leftEye.rotateAngleZ = leftStalk.rotateAngleZ;
        rightEye.rotateAngleZ = rightStalk.rotateAngleZ;
    }
}
