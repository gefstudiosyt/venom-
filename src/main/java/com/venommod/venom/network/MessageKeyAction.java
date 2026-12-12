package com.venommod.venom.network;
import com.venommod.venom.logic.AbilityHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
public class MessageKeyAction implements IMessage {
    private int action;
    public MessageKeyAction() {}
    public MessageKeyAction(int action) { this.action = action; }
    @Override public void toBytes(ByteBuf b) { b.writeInt(action); }
    @Override public void fromBytes(ByteBuf b) { action = b.readInt(); }
    public static class Handler implements IMessageHandler<MessageKeyAction, IMessage> {
        @Override public IMessage onMessage(final MessageKeyAction msg, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> AbilityHandler.handleKeyAction(player, msg.action));
            return null;
        }
    }
}
