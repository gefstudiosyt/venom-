package com.venommod.venom.entity;

import java.util.UUID;

import com.venommod.venom.logic.SlugLevels;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;

/**
 * A player-owned slugling. It has four evolution levels (see SlugLevels); level 4 is the
 * Royal Slug, a mini-boss with a name and health bar. Commands set its behaviour mode.
 */
public class EntityBabySymbioteSlug extends EntityCreature {
    private static final DataParameter<Integer> LEVEL =
            EntityDataManager.createKey(EntityBabySymbioteSlug.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> MODE =
            EntityDataManager.createKey(EntityBabySymbioteSlug.class, DataSerializers.VARINT);

    public static final int MODE_FOLLOW = 0;
    public static final int MODE_STAY = 1;
    public static final int MODE_PROTECT = 2;
    public static final int MODE_ATTACK = 3;
    public static final int MODE_RETURN = 4;

    private UUID ownerId;
    private final BossInfoServer bossInfo = new BossInfoServer(
            new TextComponentString("Royal Slug"), BossInfo.Color.PURPLE, BossInfo.Overlay.PROGRESS);
    /** World time when the Royal Devour is ready again (not saved). */
    public long devourReadyAt;
    /** Set by Hive Rush: the slug goes for this target until the given world time (not saved). */
    public EntityLivingBase rushTarget;
    public long rushUntil;

    public EntityBabySymbioteSlug(World world) {
        super(world);
        setSize(0.42F, 0.26F);
        experienceValue = 0;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(LEVEL, Integer.valueOf(1));
        dataManager.register(MODE, Integer.valueOf(MODE_FOLLOW));
    }

    public int getLevel() {
        return dataManager.get(LEVEL).intValue();
    }

    public int getMode() {
        return dataManager.get(MODE).intValue();
    }

    public void setMode(int mode) {
        dataManager.set(MODE, Integer.valueOf(Math.max(0, Math.min(MODE_RETURN, mode))));
    }

    /** Sets the evolution level, applying that level's stats and size. */
    public void setLevel(int level, boolean fullHeal) {
        int value = SlugLevels.clamp(level);
        dataManager.set(LEVEL, Integer.valueOf(value));
        applyLevelStats(value);
        updateLevelSize(value);
        if (value >= 4) {
            setCustomNameTag(SlugLevels.name(4));
            setAlwaysRenderNameTag(true);
        }
        if (fullHeal) {
            setHealth(getMaxHealth());
        } else {
            setHealth(Math.min(getHealth(), getMaxHealth()));
        }
    }

    private void applyLevelStats(int level) {
        setBase(getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), SlugLevels.health(level));
        setBase(getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SlugLevels.speed(level));
        setBase(getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE), SlugLevels.damage(level));
        setBase(getEntityAttribute(SharedMonsterAttributes.ARMOR), SlugLevels.armor(level));
        setBase(getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE),
                level >= 4 ? 0.8D : level >= 3 ? 0.4D : 0.0D);
    }

    private static void setBase(IAttributeInstance attribute, double value) {
        if (attribute != null) attribute.setBaseValue(value);
    }

    private void updateLevelSize(int level) {
        switch (level) {
            case 2: setSize(0.6F, 0.38F); break;
            case 3: setSize(0.85F, 0.55F); break;
            case 4: setSize(1.3F, 0.85F); break;
            default: setSize(0.42F, 0.26F); break;
        }
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (LEVEL.equals(key)) updateLevelSize(getLevel());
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
        tasks.addTask(3, new AIWanderUnlessStay(this));
        // No hostile-player target task is registered: it only fights for its owner.
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        applyLevelStats(1);
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        if (getLevel() >= 4) bossInfo.addPlayer(player);
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        bossInfo.removePlayer(player);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        if (getLevel() >= 4) bossInfo.setPercent(getHealth() / getMaxHealth());
        if (ownerId == null || ticksExisted % 5 != 0) return;

        EntityPlayer owner = world.getPlayerEntityByUUID(ownerId);
        if (owner == null || !owner.isEntityAlive()) {
            setAttackTarget(null);
            return;
        }
        if (getLevel() >= 4 && ticksExisted % 20 == 0 && owner instanceof EntityPlayerMP) {
            bossInfo.addPlayer((EntityPlayerMP) owner);
        }

        if (rushTarget != null) {
            if (rushTarget.isEntityAlive() && world.getTotalWorldTime() < rushUntil && getMode() != MODE_RETURN) {
                setAttackTarget(rushTarget);
                return;
            }
            rushTarget = null;
        }

        int mode = getMode();
        if (mode == MODE_RETURN) {
            setAttackTarget(null);
            if (getDistanceSq(owner) <= 16.0D) setMode(MODE_FOLLOW);
            return;
        }
        if (mode == MODE_STAY) {
            EntityLivingBase current = getAttackTarget();
            if (current != null && (!current.isEntityAlive() || getDistanceSq(current) > 36.0D)) {
                setAttackTarget(null);
            }
            return;
        }

        EntityLivingBase target = null;
        if (mode == MODE_PROTECT) {
            target = owner.getRevengeTarget();
        } else {
            Entity last = owner.getLastAttackedEntity();
            if (last instanceof EntityLivingBase) target = (EntityLivingBase) last;
            if (!validTarget(target, owner) && mode == MODE_ATTACK && ticksExisted % 20 == 0) {
                target = nearestHostile(owner);
            }
        }
        if (validTarget(target, owner)) {
            setAttackTarget(target);
        } else if (getAttackTarget() != null
                && (!getAttackTarget().isEntityAlive() || getAttackTarget() == owner)) {
            setAttackTarget(null);
        }
    }

    private boolean validTarget(EntityLivingBase target, EntityPlayer owner) {
        return target != null && target != owner && target != this && target.isEntityAlive()
                && !ThrallHelper.isOwnedBy(target, ownerId) && !ThrallHelper.isHiveMember(target);
    }

    private EntityLivingBase nearestHostile(EntityPlayer owner) {
        EntityLivingBase best = null;
        double closest = Double.MAX_VALUE;
        for (EntityMob mob : world.getEntitiesWithinAABB(EntityMob.class, owner.getEntityBoundingBox().grow(12.0D))) {
            if (!mob.isEntityAlive() || ThrallHelper.isThrall(mob)) continue;
            double distance = owner.getDistanceSq(mob);
            if (distance < closest) {
                closest = distance;
                best = mob;
            }
        }
        return best;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        int level = getLevel();
        if (hit && level >= 3 && target instanceof EntityLivingBase) {
            // Greater and Royal slugs: knockback plus a symbiote lash that spreads to nearby enemies.
            EntityLivingBase victim = (EntityLivingBase) target;
            float yaw = rotationYaw * 0.017453292F;
            victim.knockBack(this, level >= 4 ? 1.2F : 0.8F, MathHelper.sin(yaw), -MathHelper.cos(yaw));
            victim.addPotionEffect(new PotionEffect(level >= 4 ? MobEffects.WITHER : MobEffects.POISON, 60, 0));
            for (EntityLivingBase other : world.getEntitiesWithinAABB(EntityLivingBase.class,
                    victim.getEntityBoundingBox().grow(2.5D))) {
                if (other == victim || other == this || other == target || !other.isEntityAlive()) continue;
                if (other instanceof EntityPlayer || ThrallHelper.isHiveMember(other)
                        || (ownerId != null && ThrallHelper.isOwnedBy(other, ownerId))) continue;
                other.attackEntityFrom(DamageSource.causeMobDamage(this), damage * 0.4F);
            }
        }
        return hit;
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
        tag.setInteger("VenomSlugLevel", getLevel());
        tag.setInteger("VenomSlugMode", getMode());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        // Level first, so the max health is right before the saved health is applied.
        int level = tag.hasKey("VenomSlugLevel") ? SlugLevels.clamp(tag.getInteger("VenomSlugLevel")) : 1;
        dataManager.set(LEVEL, Integer.valueOf(level));
        applyLevelStats(level);
        updateLevelSize(level);
        super.readEntityFromNBT(tag);
        ownerId = tag.hasUniqueId("VenomSlugOwner") ? tag.getUniqueId("VenomSlugOwner") : null;
        setMode(tag.getInteger("VenomSlugMode"));
        if (level >= 4) {
            setCustomNameTag(SlugLevels.name(4));
            setAlwaysRenderNameTag(true);
        }
    }

    private static class AIWanderUnlessStay extends EntityAIWander {
        private final EntityBabySymbioteSlug slug;

        private AIWanderUnlessStay(EntityBabySymbioteSlug slug) {
            super(slug, 0.65D);
            this.slug = slug;
        }

        @Override
        public boolean shouldExecute() {
            return slug.getMode() != MODE_STAY && super.shouldExecute();
        }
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
            if (slug.getMode() == MODE_STAY) return false;
            owner = slug.ownerId == null ? null : slug.world.getPlayerEntityByUUID(slug.ownerId);
            if (owner == null || !owner.isEntityAlive()) return false;
            double limit = slug.getMode() == MODE_RETURN ? 16.0D : 36.0D;
            return slug.getDistanceSq(owner) > limit;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return slug.getMode() != MODE_STAY && owner != null && owner.isEntityAlive()
                    && slug.getDistanceSq(owner) > 9.0D;
        }

        @Override
        public void startExecuting() {
            slug.getNavigator().tryMoveToEntityLiving(owner, speed());
        }

        @Override
        public void updateTask() {
            if (owner != null && slug.ticksExisted % 10 == 0) {
                slug.getNavigator().tryMoveToEntityLiving(owner, speed());
            }
        }

        private double speed() {
            return slug.getMode() == MODE_RETURN ? 1.5D : 1.0D;
        }

        @Override
        public void resetTask() {
            slug.getNavigator().clearPath();
            owner = null;
        }
    }
}
