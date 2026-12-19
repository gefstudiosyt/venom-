package com.venommod.venom.entity;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.logic.BiomassHandler;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * A Corrupted Symbiote: a feral suit with no host that stalks strong symbiote hosts. It leaps at its prey,
 * steals biomass with every hit and feeds on it. Defeating it drops Biomass Clumps.
 */
public class EntityCorruptedSymbiote extends EntityMob {
    private int leapCooldown = 80;

    public EntityCorruptedSymbiote(World world) {
        super(world);
        setSize(0.9F, 2.1F);
        experienceValue = 30;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackMelee(this, 1.15D, false));
        tasks.addTask(5, new EntityAIWander(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 12.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>(this, EntityPlayer.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(VenomConfig.corrupted.health);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.29D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(VenomConfig.corrupted.damage);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote) return;
        EntityLivingBase target = getAttackTarget();
        if (--leapCooldown <= 0 && target != null && onGround) {
            double dist = getDistanceSq(target);
            if (dist > 16.0D && dist < 100.0D) {
                leapCooldown = 90;
                double dx = target.posX - posX;
                double dz = target.posZ - posZ;
                double length = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
                motionX = dx / length * 1.0D;
                motionZ = dz / length * 1.0D;
                motionY = 0.6D;
                velocityChanged = true;
                world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.HOSTILE, 1.2F, 0.4F);
            }
        }
        if (ticksExisted % 40 == 0 && world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, posX, posY + 1.0D, posZ, 4, 0.3D, 0.6D, 0.3D, 0.01D);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (hit && target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            int steal = Math.min(VenomConfig.corrupted.biomassSteal, BiomassHandler.get(player));
            if (steal > 0 && BiomassHandler.spend(player, steal)) {
                heal(steal * 0.5F);
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                        "\u00a74It tears " + steal + " biomass from us!"), true);
            }
            player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0));
        }
        return hit;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier) {
        super.dropFewItems(wasRecentlyHit, lootingModifier);
        int count = 2 + rand.nextInt(3) + lootingModifier;
        entityDropItem(new ItemStack(ModItems.BIOMASS_CLUMP, count), 0.3F);
    }

    @Override
    public boolean canAttackClass(Class<? extends EntityLivingBase> cls) {
        return true;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotion() != MobEffects.POISON && effect.getPotion() != MobEffects.WITHER
                && super.isPotionApplicable(effect);
    }
}
