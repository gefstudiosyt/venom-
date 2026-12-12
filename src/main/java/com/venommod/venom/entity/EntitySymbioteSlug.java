package com.venommod.venom.entity;

import com.venommod.venom.capability.BondPhase;
import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.network.MessageSyncSymbiote;
import com.venommod.venom.network.PacketHandler;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.entity.player.EntityPlayerMP;

/** A small ground-dwelling symbiote that stalks nearby players before bonding. */
public class EntitySymbioteSlug extends EntityMob {
    private static final double NOTICE_RANGE = 10.0D;
    private static final double FORGET_RANGE = 15.0D;
    private static final double LATCH_DISTANCE_SQ = 0.72D;

    public EntitySymbioteSlug(World world) {
        super(world);
        setSize(0.62F, 0.34F);
        experienceValue = 2;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new AIStalkPlayer(this));
        tasks.addTask(2, new EntityAIWander(this, 0.22D));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(6.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.16D);
    }

    @Override
    public float getEyeHeight() {
        return 0.16F;
    }

    private boolean isValidStalkingTarget(EntityPlayer player) {
        return player != null && !player.isDead && !player.isCreative() && !player.isSpectator();
    }

    /** Called on the logical server when the slug reaches a player. */
    private void tryLatch(EntityPlayer player) {
        if (world.isRemote || !isValidStalkingTarget(player)
                || getDistanceSq(player) > LATCH_DISTANCE_SQ) {
            return;
        }

        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            return;
        }

        ISymbiote symbiote = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (symbiote == null || symbiote.getType() != SymbioteType.NONE) {
            // A bonded player is not a suitable host, so the slug does not consume itself.
            return;
        }

        symbiote.setType(SymbioteType.VENOM);
        symbiote.setPhase(BondPhase.PHASE_1);
        symbiote.setBondTicks(0);
        symbiote.setSuitActive(false);

        if (player instanceof EntityPlayerMP) {
            PacketHandler.CHANNEL.sendTo(new MessageSyncSymbiote(symbiote), (EntityPlayerMP) player);
        }
        player.sendMessage(new TextComponentString("A symbiote slug has latched onto you! The bond is beginning..."));
        setDead();
    }

    /** Low-priority stalking AI: the slug only pursues when a player gets close. */
    private static class AIStalkPlayer extends EntityAIBase {
        private final EntitySymbioteSlug slug;
        private EntityPlayer target;

        private AIStalkPlayer(EntitySymbioteSlug slug) {
            this.slug = slug;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            target = slug.world.getClosestPlayerToEntity(slug, NOTICE_RANGE);
            return slug.isValidStalkingTarget(target);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return slug.isValidStalkingTarget(target)
                    && slug.getDistanceSq(target) <= FORGET_RANGE * FORGET_RANGE;
        }

        @Override
        public void resetTask() {
            slug.getNavigator().clearPath();
            target = null;
        }

        @Override
        public void updateTask() {
            if (!slug.isValidStalkingTarget(target)) {
                return;
            }

            slug.getLookHelper().setLookPositionWithEntity(target, 25.0F, 25.0F);
            if (slug.getDistanceSq(target) <= LATCH_DISTANCE_SQ) {
                slug.getNavigator().clearPath();
                slug.tryLatch(target);
            } else if (slug.ticksExisted % 10 == 0) {
                // Re-path periodically so the movement looks deliberate instead of jittery.
                slug.getNavigator().tryMoveToEntityLiving(target, 0.20D);
            }
        }
    }
}
