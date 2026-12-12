package com.venommod.venom.entity;

import java.util.UUID;

import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.EntityCreature;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** A player-owned slugling summoned by a fully developed Venom bond. */
public class EntityBabySymbioteSlug extends EntityCreature {
    private UUID ownerId;

    public EntityBabySymbioteSlug(World world) {
        super(world);
        setSize(0.42F, 0.26F);
        experienceValue = 0;
    }

    public void setOwnerId(UUID value) {
        ownerId = value;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public boolean isOwnedBy(UUID id) {
        return id != null && id.equals(ownerId);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new AIFollowOwner(this));
        tasks.addTask(2, new EntityAIAttackMelee(this, 1.15D, true));
        tasks.addTask(3, new EntityAIWander(this, 0.65D));
        // No hostile-player target task is registered: it only fights for its owner.
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.30D);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.5D);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || ownerId == null || ticksExisted % 5 != 0) return;

        EntityPlayer owner = world.getPlayerEntityByUUID(ownerId);
        if (owner == null || !owner.isEntityAlive()) {
            setAttackTarget(null);
            return;
        }

        Entity target = owner.getLastAttackedEntity();
        if (target instanceof net.minecraft.entity.EntityLivingBase
                && target != owner && target != this && target.isEntityAlive()
                && !ThrallHelper.isOwnedBy(target, ownerId)) {
            setAttackTarget((net.minecraft.entity.EntityLivingBase) target);
        } else if (getAttackTarget() != null
                && (!getAttackTarget().isEntityAlive() || getAttackTarget() == owner)) {
            setAttackTarget(null);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target.attackEntityFrom(DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
    }

    @Override
    public boolean isOnSameTeam(Entity entity) {
        if (ownerId != null) {
            if (entity instanceof EntityPlayer && ownerId.equals(entity.getUniqueID())) return true;
            if (entity instanceof EntityBabySymbioteSlug
                    && ownerId.equals(((EntityBabySymbioteSlug) entity).getOwnerId())) return true;
            if (ThrallHelper.isOwnedBy(entity, ownerId)) return true;
        }
        return super.isOnSameTeam(entity);
    }

    @Override
    public boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (ownerId != null) tag.setUniqueId("VenomSlugOwner", ownerId);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        ownerId = tag.hasUniqueId("VenomSlugOwner") ? tag.getUniqueId("VenomSlugOwner") : null;
    }

    private static class AIFollowOwner extends EntityAIBase {
        private final EntityBabySymbioteSlug slug;
        private EntityPlayer owner;

        private AIFollowOwner(EntityBabySymbioteSlug slug) {
            this.slug = slug;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            owner = slug.ownerId == null ? null : slug.world.getPlayerEntityByUUID(slug.ownerId);
            return owner != null && owner.isEntityAlive() && slug.getDistanceSq(owner) > 36.0D;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return owner != null && owner.isEntityAlive() && slug.getDistanceSq(owner) > 9.0D;
        }

        @Override
        public void startExecuting() {
            slug.getNavigator().tryMoveToEntityLiving(owner, 1.0D);
        }

        @Override
        public void updateTask() {
            if (owner != null && slug.ticksExisted % 10 == 0) {
                slug.getNavigator().tryMoveToEntityLiving(owner, 1.0D);
            }
        }

        @Override
        public void resetTask() {
            slug.getNavigator().clearPath();
            owner = null;
        }
    }
}
