package com.venommod.venom.entity.ai;

import java.util.UUID;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldServer;

public class EntityAIThrall extends EntityAIBase {
    private final EntityCreature creature;
    public EntityAIThrall(EntityCreature creature) { this.creature = creature; }
    @Override public boolean shouldExecute() { return !creature.world.isRemote && ThrallHelper.isThrall(creature); }
    @Override public void updateTask() {
        UUID ownerId = ThrallHelper.owner(creature);
        if (ownerId == null || !(creature.world instanceof WorldServer)) return;
        EntityPlayer owner = ((WorldServer) creature.world).getMinecraftServer().getPlayerList().getPlayerByUUID(ownerId);
        if (owner != null && owner.getLastAttackedEntity() != null && owner.getLastAttackedEntity().isEntityAlive())
            creature.setAttackTarget(owner.getLastAttackedEntity());
    }
}
