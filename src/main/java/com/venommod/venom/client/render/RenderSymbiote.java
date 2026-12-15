package com.venommod.venom.client.render;
import com.venommod.venom.Reference;
import com.venommod.venom.client.model.ModelSymbiote;
import com.venommod.venom.entity.EntitySymbiote;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
public class RenderSymbiote extends RenderLiving<EntitySymbiote> {
    public RenderSymbiote(RenderManager manager) { super(manager,new ModelSymbiote(),0.45F); }
    @Override protected ResourceLocation getEntityTexture(EntitySymbiote entity) {
        String texture=entity.getSymbioteType().getEntityTexture();
        return new ResourceLocation(Reference.MOD_ID,"textures/entity/"+(com.venommod.venom.config.VenomConfig.skins.classicSkins ? "classic/" : "")+texture+".png");
    }
}
