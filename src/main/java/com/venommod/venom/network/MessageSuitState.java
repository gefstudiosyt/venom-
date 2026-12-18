package com.venommod.venom.network;

import com.venommod.venom.MainMod;
import com.venommod.venom.capability.BondPhase;
import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** The public part of a player's symbiote (type, phase, suit on/off), sent to everyone who can see that player. */
public class MessageSuitState implements IMessage {
    private int entityId;
    private int type;
    private int phase;
    private boolean suit;

    public MessageSuitState() {}

    public MessageSuitState(EntityPlayer player, ISymbiote cap) {
        entityId = player.getEntityId();
        type = cap.getType().ordinal();
        phase = cap.getPhase().ordinal();
        suit = cap.isSuitActive();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(type);
        buffer.writeInt(phase);
        buffer.writeBoolean(suit);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        entityId = buffer.readInt();
        type = buffer.readInt();
        phase = buffer.readInt();
        suit = buffer.readBoolean();
    }

    public static class Handler implements IMessageHandler<MessageSuitState, IMessage> {
        @Override
        public IMessage onMessage(final MessageSuitState message, final MessageContext context) {
            MainMod.proxy.getThreadListener(context).addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    Entity entity = MainMod.proxy.getClientEntity(message.entityId);
                    if (!(entity instanceof EntityPlayer) || !entity.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
                    ISymbiote cap = entity.getCapability(CapabilityHandler.SYMBIOTE, null);
                    SymbioteType[] types = SymbioteType.values();
                    cap.setType(message.type >= 0 && message.type < types.length ? types[message.type] : SymbioteType.NONE);
                    cap.setPhase(BondPhase.fromOrdinal(message.phase));
                    cap.setSuitActive(message.suit);
                }
            });
            return null;
        }
    }
}
