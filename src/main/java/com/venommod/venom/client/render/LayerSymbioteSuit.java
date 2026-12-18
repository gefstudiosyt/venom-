package com.venommod.venom.client.render;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.client.model.ModelSymbioteSuit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** Renders a complete textured symbiote body over the player's normal model. */
public class LayerSymbioteSuit implements LayerRenderer<EntityPlayer> {

    private final RenderPlayer playerRenderer;
    private final ModelSymbioteSuit suitModel;

    public LayerSymbioteSuit(RenderPlayer playerRenderer, boolean smallArms) {
        this.playerRenderer = playerRenderer;
        this.suitModel = new ModelSymbioteSuit(smallArms);
    }

    @Override
    public void doRenderLayer(EntityPlayer player, float limbSwing, float limbSwingAmount,
                              float partialTicks, float ageInTicks, float netHeadYaw,
                              float headPitch, float scale) {
        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            return;
        }

        ISymbiote symbiote = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (symbiote == null || symbiote.getType() == SymbioteType.NONE || player.isInvisible()) {
            return;
        }
        float progress = com.venommod.venom.client.SuitTransform.update(player, symbiote.isSuitActive());
        if (!com.venommod.venom.client.SuitTransform.visible(progress)) {
            return;
        }

        Minecraft.getMinecraft().getTextureManager().bindTexture(getTexture(symbiote.getType()));
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        // Copy the live player model's pose so the suit follows walking, sneaking,
        // swimming-like poses, held-item arm poses, and head turns.
        suitModel.setModelAttributes(playerRenderer.getMainModel());
        suitModel.setLivingAnimations(player, limbSwing, limbSwingAmount, partialTicks);
        suitModel.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks,
            netHeadYaw, headPitch, scale, player);
        applyProgress(progress);
        suitModel.render(player, limbSwing, limbSwingAmount, ageInTicks,
            netHeadYaw, headPitch, scale);
        suitModel.setVisible(true);

        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Shows the suit piece by piece: arms 0-20%, torso 20-40%, legs 40-60%, head 60-80%, then it settles. */
    private void applyProgress(float progress) {
        if (progress >= 1.0F) {
            suitModel.setVisible(true);
            return;
        }
        suitModel.setVisible(false);
        boolean arms = progress > 0.0F;
        boolean torso = progress > 0.2F;
        boolean legs = progress > 0.4F;
        boolean head = progress > 0.6F;
        suitModel.bipedLeftArm.showModel = arms;
        suitModel.bipedRightArm.showModel = arms;
        suitModel.bipedLeftArmwear.showModel = arms;
        suitModel.bipedRightArmwear.showModel = arms;
        suitModel.bipedBody.showModel = torso;
        suitModel.bipedBodyWear.showModel = torso;
        suitModel.bipedLeftLeg.showModel = legs;
        suitModel.bipedRightLeg.showModel = legs;
        suitModel.bipedLeftLegwear.showModel = legs;
        suitModel.bipedRightLegwear.showModel = legs;
        suitModel.bipedHead.showModel = head;
        suitModel.bipedHeadwear.showModel = head;
    }

    private ResourceLocation getTexture(SymbioteType type) {
        return new ResourceLocation("venom", "textures/models/"
                + (com.venommod.venom.config.VenomConfig.skins.classicSkins ? "classic/" : "") + type.getSuitTexture() + ".png");
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
