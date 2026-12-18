package com.venommod.venom.proxy;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.init.ModEntities;
import com.venommod.venom.network.PacketHandler;
import com.venommod.venom.world.WorldGenMeteor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IThreadListener;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.registry.GameRegistry;

public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
        CapabilityHandler.register();
        PacketHandler.register();
        ModEntities.register();
        GameRegistry.registerWorldGenerator(new WorldGenMeteor(), 0);
    }
    public void init(FMLInitializationEvent event) {}
    public void postInit(FMLPostInitializationEvent event) {}
    /** Client only: looks up an entity of the client world by id; null on a dedicated server. */
    public net.minecraft.entity.Entity getClientEntity(int id) { return null; }
    public EntityPlayer getPlayer(MessageContext ctx) { return ctx.getServerHandler().player; }
    public IThreadListener getThreadListener(MessageContext ctx) { return ctx.getServerHandler().player.getServerWorld(); }
}
