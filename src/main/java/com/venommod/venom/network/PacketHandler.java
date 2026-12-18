package com.venommod.venom.network;
import com.venommod.venom.Reference;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
public final class PacketHandler {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Reference.MOD_ID);
    private static boolean registered;
    private PacketHandler() {}
    public static void register() {
        if (registered) return;
        int id = 0;
        CHANNEL.registerMessage(MessageSyncSymbiote.Handler.class, MessageSyncSymbiote.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(MessageKeyAction.Handler.class, MessageKeyAction.class, id++, Side.SERVER);
        CHANNEL.registerMessage(MessageSuitState.Handler.class, MessageSuitState.class, id++, Side.CLIENT);
        registered = true;
    }
}
