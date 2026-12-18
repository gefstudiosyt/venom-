package com.venommod.venom.capability;

import com.venommod.venom.Reference;
import com.venommod.venom.network.MessageSyncSymbiote;
import com.venommod.venom.network.PacketHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;

public final class CapabilityHandler {
    @CapabilityInject(ISymbiote.class) public static Capability<ISymbiote> SYMBIOTE = null;
    private static final ResourceLocation KEY = new ResourceLocation(Reference.MOD_ID, "symbiote");
    private CapabilityHandler() {}
    public static void register() {
        CapabilityManager.INSTANCE.register(ISymbiote.class, new SymbioteStorage(), Symbiote::new);
        MinecraftForge.EVENT_BUS.register(new ForgeEvents());
        FMLCommonHandler.instance().bus().register(new FmlEvents());
    }
    public static void sync(EntityPlayer player) {
        if (!player.world.isRemote && player.hasCapability(SYMBIOTE, null))
        {
            ISymbiote cap = player.getCapability(SYMBIOTE, null);
            PacketHandler.CHANNEL.sendTo(new MessageSyncSymbiote(cap), (net.minecraft.entity.player.EntityPlayerMP) player);
            // everyone who can see this player also needs to see the suit
            PacketHandler.CHANNEL.sendToAllTracking(new com.venommod.venom.network.MessageSuitState(player, cap), player);
        }
    }
    public static class ForgeEvents {
        @SubscribeEvent public void attach(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof EntityPlayer) event.addCapability(KEY, new SymbioteProvider());
        }
        @SubscribeEvent public void startTracking(PlayerEvent.StartTracking event) {
            if (event.getTarget() instanceof EntityPlayer && event.getEntityPlayer() instanceof net.minecraft.entity.player.EntityPlayerMP
                    && event.getTarget().hasCapability(SYMBIOTE, null)) {
                EntityPlayer target = (EntityPlayer) event.getTarget();
                PacketHandler.CHANNEL.sendTo(new com.venommod.venom.network.MessageSuitState(target, target.getCapability(SYMBIOTE, null)),
                        (net.minecraft.entity.player.EntityPlayerMP) event.getEntityPlayer());
            }
        }
        @SubscribeEvent public void clone(PlayerEvent.Clone event) {
            if (event.getOriginal().hasCapability(SYMBIOTE, null) && event.getEntityPlayer().hasCapability(SYMBIOTE, null)) {
                event.getEntityPlayer().getCapability(SYMBIOTE, null).copyFrom(event.getOriginal().getCapability(SYMBIOTE, null));
                sync(event.getEntityPlayer());
            }
        }
    }
    public static class FmlEvents {
        @SubscribeEvent public void login(PlayerLoggedInEvent event) { sync(event.player); }
        @SubscribeEvent public void respawn(PlayerRespawnEvent event) { sync(event.player); }
        @SubscribeEvent public void dimension(PlayerChangedDimensionEvent event) { sync(event.player); }
    }
}
