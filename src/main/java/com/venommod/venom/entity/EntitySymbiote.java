package com.venommod.venom.entity;

import java.util.Random;

import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.init.ModSounds;
import com.venommod.venom.item.ItemSymbioteVial;
import com.venommod.venom.logic.SymbioteManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/** A free symbiote. It is neutral until hurt, never despawns, and bonds on right-click. */
public class EntitySymbiote extends EntityCreature {
    private static final DataParameter<Integer> VARIANT =
            EntityDataManager.createKey(EntitySymbiote.class, DataSerializers.VARINT);

    public EntitySymbiote(World world) {
        super(world);
        setSize(0.8F, 1.9F);
        enablePersistence();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(VARIANT, SymbioteType.VENOM.ordinal());
    }

    public static SymbioteType rollVariant(Random random) {
        if (random.nextInt(1000) < VenomConfig.meteor.royalChancePermille) return SymbioteType.ROYAL;
        if (random.nextInt(100) < VenomConfig.meteor.riotChance) return SymbioteType.RIOT;
        if (random.nextInt(100) < VenomConfig.meteor.kingChance) return SymbioteType.KING_IN_BLACK;
        if (random.nextInt(100) < VenomConfig.meteor.toxinChance) return SymbioteType.TOXIN;
        if (random.nextInt(100) < VenomConfig.meteor.agentChance) return SymbioteType.AGENT_VENOM;
        if (random.nextInt(100) < VenomConfig.meteor.emberChance) return SymbioteType.EMBER;
        if (random.nextInt(100) < VenomConfig.meteor.quarryChance) return SymbioteType.QUARRY;
        if (random.nextInt(100) < VenomConfig.meteor.eclipseChance) return SymbioteType.ECLIPSE;
        int roll = random.nextInt(100);
        if (roll < VenomConfig.meteor.antiVenomChance) return SymbioteType.ANTI_VENOM;
        int used = VenomConfig.meteor.antiVenomChance;
        if (roll < used + VenomConfig.meteor.carnageChance) return SymbioteType.CARNAGE;
        used += VenomConfig.meteor.carnageChance;
        if (roll < used + VenomConfig.meteor.rareMutationChance) {
            SymbioteType[] all = SymbioteType.values();
            SymbioteType first = SymbioteType.AZURE;
            return all[first.ordinal() + random.nextInt(SymbioteType.ROYAL.ordinal() - first.ordinal())];
        }
        return SymbioteType.VENOM;
    }

    public void setSymbioteType(SymbioteType value) {
        SymbioteType v = value == null || value == SymbioteType.NONE ? SymbioteType.VENOM : value;
        dataManager.set(VARIANT, v.ordinal());
    }

    public SymbioteType getSymbioteType() {
        int i = dataManager.get(VARIANT);
        SymbioteType[] all = SymbioteType.values();
        return i > 0 && i < all.length ? all[i] : SymbioteType.VENOM;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, true));
        tasks.addTask(6, new EntityAIWander(this, 0.8D));
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(24.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.28D);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0D);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target.attackEntityFrom(DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (world.isRemote) return true;
        if (SymbioteManager.bond(player, getSymbioteType())) {
            setDead();
        } else {
            player.sendStatusMessage(new TextComponentString("You already carry a symbiote."), true);
        }
        return true;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier) {
        ItemStack vial = new ItemStack(ModItems.SYMBIOTE_VIAL);
        ItemSymbioteVial.setType(vial, getSymbioteType());
        entityDropItem(vial, 0.0F);
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.SYMBIOTE_WHISPER; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SLIME_DEATH; }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SymbioteVariant", getSymbioteType().ordinal());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        SymbioteType[] all = SymbioteType.values();
        int i = tag.getInteger("SymbioteVariant");
        setSymbioteType(i > 0 && i < all.length ? all[i] : SymbioteType.VENOM);
    }
}
