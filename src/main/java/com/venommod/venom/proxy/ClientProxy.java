package com.venommod.venom.proxy;

import com.venommod.venom.client.ClientEventHandler;
import com.venommod.venom.client.KeyBindings;
import com.venommod.venom.client.render.RenderSymbiote;
import com.venommod.venom.client.render.LayerSymbioteSuit;
import com.venommod.venom.client.render.RenderTendril;
import com.venommod.venom.client.render.RenderSpike;
import com.venommod.venom.client.render.RenderSymbioteSlug;
import com.venommod.venom.client.render.RenderBabySymbioteSlug;
import com.venommod.venom.entity.EntitySymbiote;
import com.venommod.venom.entity.EntityTendril;
import com.venommod.venom.entity.EntitySymbioteSpike;
import com.venommod.venom.entity.EntitySymbioteSlug;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderPlayer;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IThreadListener;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        RenderingRegistry.registerEntityRenderingHandler(EntitySymbiote.class, RenderSymbiote::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityTendril.class, RenderTendril::new);
        RenderingRegistry.registerEntityRenderingHandler(EntitySymbioteSpike.class, RenderSpike::new);
        RenderingRegistry.registerEntityRenderingHandler(EntitySymbioteSlug.class, RenderSymbioteSlug::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityBabySymbioteSlug.class, RenderBabySymbioteSlug::new);
        RenderingRegistry.registerEntityRenderingHandler(
                com.venommod.venom.entity.EntitySymbioteSpawn.class,
                com.venommod.venom.client.render.RenderSymbioteSpawn::new);
        RenderingRegistry.registerEntityRenderingHandler(
                com.venommod.venom.entity.EntityAncientSymbiote.class,
                com.venommod.venom.client.render.RenderAncientSymbiote::new);
        RenderingRegistry.registerEntityRenderingHandler(
                com.venommod.venom.entity.EntityCorruptedSymbiote.class,
                com.venommod.venom.client.render.RenderCorruptedSymbiote::new);
    }
    @Override public void init(FMLInitializationEvent event) {
        super.init(event);
        KeyBindings.register();
        FMLCommonHandler.instance().bus().register(new KeyBindings());
        MinecraftForge.EVENT_BUS.register(new ClientEventHandler());
        // Vials: the liquid layer (tint index 1) takes the colour of the stored symbiote type.
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler(
                (stack, tintIndex) -> tintIndex == 1
                        ? com.venommod.venom.item.ItemSymbioteVial.getType(stack).getTint() : 0xFFFFFF,
                com.venommod.venom.init.ModItems.SYMBIOTE_VIAL);

        // Register on both player renderers. The "slim" renderer uses Alex's
        // narrower arm geometry; "default" uses Steve's regular arm width.
        for (Map.Entry<String, RenderPlayer> entry : Minecraft.getMinecraft()
                .getRenderManager().getSkinMap().entrySet()) {
            boolean slimArms = "slim".equalsIgnoreCase(entry.getKey());
            entry.getValue().addLayer(new LayerSymbioteSuit(entry.getValue(), slimArms));
        }
    }
    @Override public void postInit(FMLPostInitializationEvent event) { super.postInit(event); }
    @Override public net.minecraft.entity.Entity getClientEntity(int id) {
        return Minecraft.getMinecraft().world == null ? null : Minecraft.getMinecraft().world.getEntityByID(id);
    }
    @Override public EntityPlayer getPlayer(MessageContext ctx) {
        return ctx.side.isClient() ? Minecraft.getMinecraft().player : super.getPlayer(ctx);
    }
    @Override public IThreadListener getThreadListener(MessageContext ctx) {
        return ctx.side.isClient() ? Minecraft.getMinecraft() : super.getThreadListener(ctx);
    }
}
