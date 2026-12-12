package com.venommod.venom.client.render;

import com.venommod.venom.client.model.ModelSymbioteProjectile;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/** Shared directional renderer for the mod's custom 3D symbiote projectiles. */
public abstract class RenderSymbioteProjectile<T extends EntityThrowable> extends Render<T> {
    private static final float MODEL_SCALE = 0.0625F;

    private final ModelSymbioteProjectile model;
    private final ResourceLocation texture;

    protected RenderSymbioteProjectile(RenderManager manager, boolean spike, String texturePath) {
        super(manager);
        this.model = new ModelSymbioteProjectile(spike);
        this.texture = new ResourceLocation("venom", texturePath);
        this.shadowSize = 0.0F;
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks) {
        float yaw = entity.prevRotationYaw
            + MathHelper.wrapDegrees(entity.rotationYaw - entity.prevRotationYaw) * partialTicks;
        float pitch = entity.prevRotationPitch
            + MathHelper.wrapDegrees(entity.rotationPitch - entity.prevRotationPitch) * partialTicks;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        // The model's pointed end faces local -Z. These rotations align it to motion.
        GlStateManager.rotate(yaw - 180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(texture);
        model.render(entity, 0.0F, 0.0F, entity.ticksExisted + partialTicks,
            0.0F, 0.0F, MODEL_SCALE);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return texture;
    }
}
