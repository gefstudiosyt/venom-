package com.venommod.venom.network;

import com.venommod.venom.MainMod;
import com.venommod.venom.capability.BondPhase;
import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MessageSyncSymbiote implements IMessage {
    private int type;
    private int phase;
    private int flags;
    private int ability;
    private int mind;
    private int retract;
    private int hiveFollowers;
    private int biomass;
    private long ticks;
    private int mutations;

    public MessageSyncSymbiote() {}

    public MessageSyncSymbiote(ISymbiote cap) {
        type = cap.getType().ordinal();
        phase = cap.getPhase().ordinal();
        flags = cap.isSuitActive() ? 1 : 0;
        ability = cap.getAbilityCooldown();
        mind = cap.getMindControlCooldown();
        retract = cap.getRetractCooldown();
        hiveFollowers = cap.getHiveFollowers();
        biomass = cap.getBiomass();
        ticks = cap.getBondTicks();
        mutations = cap.getMutations();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(type);
        buffer.writeInt(phase);
        buffer.writeInt(flags);
        buffer.writeInt(ability);
        buffer.writeInt(mind);
        buffer.writeInt(retract);
        buffer.writeInt(hiveFollowers);
        buffer.writeInt(biomass);
        buffer.writeLong(ticks);
        buffer.writeInt(mutations);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        type = buffer.readInt();
        phase = buffer.readInt();
        flags = buffer.readInt();
        ability = buffer.readInt();
        mind = buffer.readInt();
        retract = buffer.readInt();
        hiveFollowers = buffer.readInt();
        biomass = buffer.readInt();
        ticks = buffer.readLong();
        mutations = buffer.readInt();
    }

    public static class Handler implements IMessageHandler<MessageSyncSymbiote, IMessage> {
        @Override
        public IMessage onMessage(final MessageSyncSymbiote message, final MessageContext context) {
            MainMod.proxy.getThreadListener(context).addScheduledTask(() -> {
                EntityPlayer player = MainMod.proxy.getPlayer(context);
                if (player == null || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;

                ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
                SymbioteType[] types = SymbioteType.values();
                cap.setType(message.type >= 0 && message.type < types.length
                        ? types[message.type] : SymbioteType.NONE);
                cap.setPhase(BondPhase.fromOrdinal(message.phase));
                cap.setSuitActive((message.flags & 1) != 0);
                cap.setAbilityCooldown(message.ability);
                cap.setMindControlCooldown(message.mind);
                cap.setRetractCooldown(message.retract);
                cap.setHiveFollowers(message.hiveFollowers);
                cap.setBiomass(message.biomass);
                cap.setBondTicks(message.ticks);
                cap.setMutations(message.mutations);
            });
            return null;
        }
    }
}
