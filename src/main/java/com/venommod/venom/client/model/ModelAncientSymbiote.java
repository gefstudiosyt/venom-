package com.venommod.venom.client.model;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/**
 * The boss' five bodies, one per phase: a crawling blob, a first humanoid body with tendrils,
 * the armoured Hive Lord, the many-limbed Ancient One with a crest, and the True Ancient with a crown
 * and enormous tendrils. All of them share one 128x128 texture made of four 64x64 swatches.
 */
public class ModelAncientSymbiote extends ModelBase {
    // swatch origins inside the texture
    private static final int[] GOO = {0, 0};
    private static final int[] ARMOR = {64, 0};
    private static final int[] TENDRIL = {0, 64};
    private static final int[] BONE = {64, 64};

    /** Phase to draw (1-5); set by the renderer before every render. */
    public int phase = 1;

    private final Figure[] figures = new Figure[5];

    private static final class Figure {
        final List<ModelRenderer> roots = new ArrayList<ModelRenderer>();
        final List<ModelRenderer> tendrils = new ArrayList<ModelRenderer>();
        final List<float[]> tendrilBase = new ArrayList<float[]>();
        final List<ModelRenderer> extraArms = new ArrayList<ModelRenderer>();
        final List<ModelRenderer> blobLayers = new ArrayList<ModelRenderer>();
        ModelRenderer head, legL, legR, armL, armR;
    }

    public ModelAncientSymbiote() {
        textureWidth = 128;
        textureHeight = 128;
        figures[0] = blob();
        figures[1] = humanoid(2);
        figures[2] = humanoid(3);
        figures[3] = humanoid(4);
        figures[4] = humanoid(5);
    }

    // ------------------------------------------------------------------ builders

    private ModelRenderer part(Figure f, int[] tex, float px, float py, float pz, boolean root) {
        ModelRenderer r = new ModelRenderer(this, tex[0], tex[1]);
        r.setRotationPoint(px, py, pz);
        if (root) f.roots.add(r);
        return r;
    }

    private ModelRenderer child(ModelRenderer parent, int[] tex, float px, float py, float pz,
                                float x, float y, float z, int w, int h, int d) {
        ModelRenderer r = new ModelRenderer(this, tex[0], tex[1]);
        r.setRotationPoint(px, py, pz);
        r.addBox(x, y, z, w, h, d);
        parent.addChild(r);
        return r;
    }

    private Figure blob() {
        Figure f = new Figure();
        ModelRenderer base = part(f, GOO, 0, 0, 0, true);
        base.addBox(-7, 20, -7, 14, 4, 14);
        ModelRenderer mid = part(f, GOO, 0, 0, 0, true);
        mid.addBox(-5, 16, -5, 10, 4, 10);
        ModelRenderer top = part(f, GOO, 0, 0, 0, true);
        top.addBox(-3, 13, -3, 6, 3, 6);
        f.blobLayers.add(mid);
        f.blobLayers.add(top);
        // eyes and a few crawling pseudopods
        ModelRenderer eyes = part(f, BONE, 0, 0, 0, true);
        eyes.addBox(-3.5F, 17, -5.3F, 2, 2, 1);
        eyes.addBox(1.5F, 17, -5.3F, 2, 2, 1);
        f.blobLayers.add(eyes);
        float[][] feet = {{-7, -4}, {7, -2}, {-5, 7}, {6, 6}, {0, -7}};
        for (float[] p : feet) {
            ModelRenderer tendril = part(f, TENDRIL, p[0], 22, p[1], true);
            tendril.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 8);
            tendril.rotateAngleY = (float) Math.atan2(p[0], -p[1]) + (float) Math.PI;
            f.tendrils.add(tendril);
            f.tendrilBase.add(new float[]{0.0F, tendril.rotateAngleY});
        }
        return f;
    }

    private Figure humanoid(int phase) {
        Figure f = new Figure();
        int legH, torsoH, torsoW, torsoD, headS, armW, armH;
        switch (phase) {
            case 2:  legH = 11; torsoH = 10; torsoW = 8;  torsoD = 5; headS = 7;  armW = 3; armH = 11; break;
            case 3:  legH = 12; torsoH = 12; torsoW = 10; torsoD = 6; headS = 8;  armW = 4; armH = 13; break;
            case 4:  legH = 13; torsoH = 13; torsoW = 12; torsoD = 7; headS = 9;  armW = 4; armH = 14; break;
            default: legH = 14; torsoH = 14; torsoW = 14; torsoD = 8; headS = 10; armW = 5; armH = 16; break;
        }
        int legW = torsoW / 2;
        float legY = 24 - legH;
        float torsoY = legY - torsoH;

        // legs
        f.legL = part(f, GOO, -legW / 2.0F, legY, 0, true);
        f.legL.addBox(-legW / 2.0F, 0, -legW / 2.0F, legW, legH, legW);
        f.legR = part(f, GOO, legW / 2.0F, legY, 0, true);
        f.legR.addBox(-legW / 2.0F, 0, -legW / 2.0F, legW, legH, legW);

        // torso
        ModelRenderer torso = part(f, GOO, 0, torsoY, 0, true);
        torso.addBox(-torsoW / 2.0F, 0, -torsoD / 2.0F, torsoW, torsoH, torsoD);

        // head with glowing eyes and a toothy line
        f.head = part(f, GOO, 0, torsoY, 0, true);
        f.head.addBox(-headS / 2.0F, -headS, -headS / 2.0F, headS, headS, headS);
        child(f.head, BONE, 0, 0, 0, -headS / 2.0F + 1, -headS * 0.62F, -headS / 2.0F - 0.3F, 2, 1, 1);
        child(f.head, BONE, 0, 0, 0, headS / 2.0F - 3, -headS * 0.62F, -headS / 2.0F - 0.3F, 2, 1, 1);
        if (phase >= 3) {
            child(f.head, BONE, 0, 0, 0, -headS / 3.0F, -headS * 0.25F, -headS / 2.0F - 0.3F, (int) (headS * 0.66F), 1, 1);
        }

        // arms
        f.armL = part(f, GOO, -(torsoW / 2.0F + armW / 2.0F), torsoY + 2, 0, true);
        f.armL.addBox(-armW / 2.0F, -2, -armW / 2.0F, armW, armH, armW);
        f.armR = part(f, GOO, torsoW / 2.0F + armW / 2.0F, torsoY + 2, 0, true);
        f.armR.addBox(-armW / 2.0F, -2, -armW / 2.0F, armW, armH, armW);

        // armour, growing with the phase
        if (phase >= 3) {
            child(f.armL, ARMOR, 0, 0, 0, -armW / 2.0F - 1, -3, -armW / 2.0F - 1, armW + 2, 3, armW + 2);
            child(f.armR, ARMOR, 0, 0, 0, -armW / 2.0F - 1, -3, -armW / 2.0F - 1, armW + 2, 3, armW + 2);
            child(torso, ARMOR, 0, 0, 0, -torsoW / 2.0F - 0.5F, 1, -torsoD / 2.0F - 1, torsoW + 1, (int) (torsoH * 0.6F), 1);
        }
        if (phase >= 4) {
            child(f.head, ARMOR, 0, 0, 0, -headS / 2.0F - 0.5F, -headS - 1, -headS / 2.0F - 0.5F, headS + 1, 2, headS + 1);
            child(f.legL, ARMOR, 0, 0, 0, -legW / 2.0F - 0.5F, legH * 0.4F, -legW / 2.0F - 1, legW + 1, 3, 1);
            child(f.legR, ARMOR, 0, 0, 0, -legW / 2.0F - 0.5F, legH * 0.4F, -legW / 2.0F - 1, legW + 1, 3, 1);
            child(torso, ARMOR, 0, 0, 0, -torsoW / 2.0F - 1, -1, -torsoD / 2.0F - 0.5F, torsoW + 2, 3, torsoD + 1);
            // crest: three bone spikes along the top of the head
            for (int i = -1; i <= 1; i++) {
                ModelRenderer spike = child(f.head, BONE, i * 2.5F, -headS - 1, 0, -1, -(i == 0 ? 6 : 4), -1, 2, i == 0 ? 6 : 4, 2);
                spike.rotateAngleZ = i * 0.25F;
            }
        }
        if (phase >= 5) {
            // crown: a fan of tall bone spikes around the back of the head
            for (int i = -3; i <= 3; i++) {
                int len = 10 - Math.abs(i);
                ModelRenderer spike = child(f.head, BONE, i * 1.8F, -headS - 1, headS * 0.2F, -1, -len, -1, 2, len, 2);
                spike.rotateAngleZ = i * 0.2F;
                spike.rotateAngleX = 0.25F;
            }
            child(f.armL, ARMOR, 0, 0, 0, -armW / 2.0F - 2, -6, -1, 2, 6, 2);
            child(f.armR, ARMOR, 0, 0, 0, armW / 2.0F, -6, -1, 2, 6, 2);
        }

        // second pair of limbs: Ancient One and True Ancient
        if (phase >= 4) {
            int len = phase >= 5 ? 14 : 10;
            for (int side = -1; side <= 1; side += 2) {
                ModelRenderer limb = part(f, TENDRIL, side * (torsoW / 2.0F), torsoY + torsoH * 0.55F, torsoD * 0.1F, true);
                limb.addBox(-1.5F, 0, -1.5F, 3, len, 3);
                limb.rotateAngleZ = side * -0.55F;
                f.extraArms.add(limb);
            }
        }

        // tendrils fanning out of the back
        int count = phase == 2 ? 2 : phase == 3 ? 4 : phase == 4 ? 6 : 8;
        int len = phase == 2 ? 10 : phase == 3 ? 12 : phase == 4 ? 14 : 18;
        int thick = phase >= 5 ? 3 : 2;
        for (int i = 0; i < count; i++) {
            float k = count == 1 ? 0.0F : (i / (float) (count - 1)) * 2.0F - 1.0F;      // -1 .. 1
            ModelRenderer t = part(f, TENDRIL, k * (torsoW / 2.0F - 1), torsoY + torsoH * 0.35F, torsoD / 2.0F, true);
            t.addBox(-thick / 2.0F, -thick / 2.0F, 0, thick, thick, len);
            float baseX = -0.35F - 0.12F * (i % 2);
            float baseY = k * 0.9F;
            t.rotateAngleX = baseX;
            t.rotateAngleY = baseY;
            f.tendrils.add(t);
            f.tendrilBase.add(new float[]{baseX, baseY});
        }
        return f;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        Figure f = figures[Math.max(1, Math.min(5, phase)) - 1];
        for (ModelRenderer r : f.roots) {
            r.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scaleFactor, Entity entity) {
        Figure f = figures[Math.max(1, Math.min(5, phase)) - 1];
        float swing = MathHelper.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;

        if (phase == 1) {
            float w = MathHelper.sin(ageInTicks * 0.1F);
            for (int i = 0; i < f.blobLayers.size(); i++) {
                f.blobLayers.get(i).rotationPointY = -w * (0.4F + 0.3F * i);
            }
        } else {
            f.legL.rotateAngleX = swing;
            f.legR.rotateAngleX = -swing;
            f.armL.rotateAngleX = -swing * 0.8F;
            f.armR.rotateAngleX = swing * 0.8F;
            if (entity instanceof net.minecraft.entity.EntityLivingBase) {
                float attack = ((net.minecraft.entity.EntityLivingBase) entity).swingProgress;
                if (attack > 0.0F) {
                    f.armR.rotateAngleX = -MathHelper.sin(attack * (float) Math.PI) * 1.7F;
                    f.armL.rotateAngleX = f.armR.rotateAngleX * 0.8F;
                }
            }
            f.head.rotateAngleY = netHeadYaw * 0.017453292F;
            f.head.rotateAngleX = headPitch * 0.017453292F;
            for (int i = 0; i < f.extraArms.size(); i++) {
                int side = i == 0 ? -1 : 1;
                f.extraArms.get(i).rotateAngleX = -swing * 0.5F + MathHelper.sin(ageInTicks * 0.08F + i) * 0.1F;
                f.extraArms.get(i).rotateAngleZ = side * -0.55F + MathHelper.cos(ageInTicks * 0.07F + i) * 0.08F;
            }
        }
        for (int i = 0; i < f.tendrils.size(); i++) {
            float[] base = f.tendrilBase.get(i);
            f.tendrils.get(i).rotateAngleX = base[0] + MathHelper.sin(ageInTicks * 0.09F + i * 0.9F) * 0.18F;
            f.tendrils.get(i).rotateAngleY = base[1] + MathHelper.cos(ageInTicks * 0.07F + i * 1.3F) * 0.14F;
        }
    }
}
