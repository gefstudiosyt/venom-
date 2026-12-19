package com.venommod.venom.tile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.logic.BondProgression;
import com.venommod.venom.logic.SlugLevels;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.WorldServer;

/**
 * The Hive Core: a player-owned nest. It keeps a biomass bank and a pen of stored slugs, heals the owner's
 * slugs, poisons and slows intruders, and (from level 2) runs a fusion chamber that merges two slugs.
 * Level 4 exists only for Royal owners.
 */
public class TileHiveCore extends TileEntity implements ITickable {
    private UUID owner;
    private int level = 1;
    private int bank;
    private final List<NBTTagCompound> stored = new ArrayList<NBTTagCompound>();

    // fusion chamber state (not saved: an interrupted fusion simply stops)
    private int fusionTicks;
    private int fusionTotal;
    private int resultLevel;
    private EntityBabySymbioteSlug fuseA;
    private EntityBabySymbioteSlug fuseB;

    // ------------------------------------------------------------------ accessors

    public UUID getOwner() { return owner; }
    public void setOwner(UUID id) { owner = id; markDirty(); }
    public int getLevel() { return level; }
    public int getBank() { return bank; }
    public int getStoredCount() { return stored.size(); }
    public boolean isFusing() { return fusionTicks > 0; }

    public int maxLevel(boolean royal) {
        return royal ? 4 : Math.max(1, Math.min(3, VenomConfig.hiveCore.maxLevel));
    }

    public int radius() {
        return VenomConfig.hiveCore.baseRadius + VenomConfig.hiveCore.radiusPerLevel * (level - 1);
    }

    public int slugCapacity() {
        return VenomConfig.hiveCore.slugSlotsBase + VenomConfig.hiveCore.slugSlotsPerLevel * (level - 1);
    }

    public int upgradeCost() {
        int[] costs = VenomConfig.hiveCore.upgradeBiomass;
        int index = Math.max(0, Math.min(costs.length - 1, level - 1));
        return costs.length == 0 ? 100 : Math.max(0, costs[index]);
    }

    public void upgrade() { level++; markDirty(); }

    public int deposit(int amount) {
        int room = Math.max(0, VenomConfig.hiveCore.bankMax - bank);
        int added = Math.min(room, Math.max(0, amount));
        bank += added;
        markDirty();
        return added;
    }

    public int withdraw(int amount) {
        int taken = Math.min(bank, Math.max(0, amount));
        bank -= taken;
        markDirty();
        return taken;
    }

    // ------------------------------------------------------------------ slug storage

    public boolean store(EntityBabySymbioteSlug slug) {
        if (stored.size() >= slugCapacity() || fusionBusy(slug)) return false;
        NBTTagCompound tag = new NBTTagCompound();
        slug.writeToNBT(tag);
        tag.setString("id", EntityList.getKey(slug).toString());
        stored.add(tag);
        // the slug leaves the world but keeps its hive slot: the owner's follower count is untouched
        slug.setDead();
        markDirty();
        return true;
    }

    public boolean release() {
        if (stored.isEmpty() || world.isRemote) return false;
        NBTTagCompound tag = stored.get(stored.size() - 1);
        tag.removeTag("UUIDMost");
        tag.removeTag("UUIDLeast");
        Entity entity = EntityList.createEntityFromNBT(tag, world);
        if (!(entity instanceof EntityBabySymbioteSlug)) {
            stored.remove(stored.size() - 1);
            markDirty();
            return false;
        }
        entity.setLocationAndAngles(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
        if (!world.spawnEntity(entity)) return false;
        stored.remove(stored.size() - 1);
        markDirty();
        return true;
    }

    /** Called when the block is broken: everything stored comes back out. */
    public void releaseAll() {
        while (!stored.isEmpty() && release()) { /* keep going */ }
    }

    private boolean fusionBusy(Entity slug) {
        return fusionTicks > 0 && (slug == fuseA || slug == fuseB);
    }

    // ------------------------------------------------------------------ fusion chamber

    /** Starts fusing the best pair of the owner's slugs near the core. Returns a message for the player. */
    public String startFusion(EntityPlayer player, boolean royal) {
        if (fusionTicks > 0) return "The fusion chamber is already working.";
        if (level < 2) return "The fusion chamber needs a level 2 core.";
        List<EntityBabySymbioteSlug> pool = new ArrayList<EntityBabySymbioteSlug>();
        int chosen = 0;
        List<EntityBabySymbioteSlug> near = new ArrayList<EntityBabySymbioteSlug>();
        for (EntityBabySymbioteSlug slug : world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class,
                new AxisAlignedBB(pos).grow(radius()))) {
            if (slug.isEntityAlive() && slug.isOwnedBy(owner)) near.add(slug);
        }
        for (int candidate = 3; candidate >= 1; candidate--) {
            if (candidate + 1 > level || (candidate + 1 >= 4 && !royal)) continue;
            pool.clear();
            for (EntityBabySymbioteSlug slug : near) {
                if (slug.getLevel() == candidate) pool.add(slug);
            }
            if (pool.size() >= 2) {
                chosen = candidate;
                break;
            }
        }
        if (chosen == 0) return "We need two slugs of the same level near the core (level " + level
                + " cores can make up to level " + level + " slugs).";
        int result = chosen + 1;
        int cost = SlugLevels.fusionBiomass(result);
        if (bank < cost) return "The bank holds " + bank + " biomass; this fusion needs " + cost + ".";
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        int delta = SlugLevels.slotCost(result) - 2 * SlugLevels.slotCost(chosen);
        if (cap != null && delta > 0 && cap.getHiveFollowers() + delta > BondProgression.hiveCapacity(cap)) {
            return "The hive has no room for a stronger slug.";
        }
        fuseA = pool.get(0);
        fuseB = pool.get(1);
        resultLevel = result;
        fusionTotal = Math.max(20, VenomConfig.hiveCore.fusionTicks);
        fusionTicks = fusionTotal;
        world.playSound(null, pos, SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.BLOCKS, 1.0F, 0.5F);
        return "The chamber begins to fuse two level " + chosen + " slugs.";
    }

    private void tickFusion() {
        if (fuseA == null || fuseB == null || !fuseA.isEntityAlive() || !fuseB.isEntityAlive()
                || fuseA.world != world || fuseB.world != world) {
            abortFusion();
            return;
        }
        int elapsed = fusionTotal - fusionTicks;
        double progress = elapsed / (double) fusionTotal;
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.4D + Math.sin(progress * Math.PI * 0.5D) * 0.8D;
        double cz = pos.getZ() + 0.5D;
        double gap = 0.9D * (1.0D - 0.85D * progress * progress);
        double spin = elapsed * (0.2D + 0.4D * progress);
        fuseA.setPositionAndUpdate(cx + Math.cos(spin) * gap, cy, cz + Math.sin(spin) * gap);
        fuseB.setPositionAndUpdate(cx - Math.cos(spin) * gap, cy, cz - Math.sin(spin) * gap);
        fuseA.motionX = fuseA.motionY = fuseA.motionZ = 0.0D;
        fuseB.motionX = fuseB.motionY = fuseB.motionZ = 0.0D;
        fuseA.setAttackTarget(null);
        fuseB.setAttackTarget(null);
        fuseA.fallDistance = 0.0F;
        fuseB.fallDistance = 0.0F;
        if (elapsed % 5 == 0) {
            fuseA.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 12, 0, true, false));
            fuseB.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 12, 0, true, false));
        }
        if (world instanceof WorldServer) {
            WorldServer ws = (WorldServer) world;
            if (elapsed % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    double angle = spin * 1.5D + i * (Math.PI * 2.0D / 3.0D);
                    ws.spawnParticle(EnumParticleTypes.SMOKE_LARGE, cx + Math.cos(angle) * 1.1D * (1.0D - progress * 0.5D),
                            cy + progress * 0.6D, cz + Math.sin(angle) * 1.1D * (1.0D - progress * 0.5D), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (elapsed % 3 == 0) {
                ws.spawnParticle(EnumParticleTypes.SPELL_WITCH, cx, pos.getY() + 1.2D, cz, 3, 0.5D, 0.2D, 0.5D, 0.02D);
            }
        }
        if (elapsed % 10 == 0) {
            world.playSound(null, pos, SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.BLOCKS, 0.8F, 0.5F + (float) progress);
        }
        if (--fusionTicks <= 0) finishFusion(cx, cy, cz);
    }

    private void abortFusion() {
        fusionTicks = 0;
        fuseA = null;
        fuseB = null;
    }

    private void finishFusion(double cx, double cy, double cz) {
        EntityBabySymbioteSlug a = fuseA;
        EntityBabySymbioteSlug b = fuseB;
        int result = resultLevel;
        abortFusion();
        int cost = SlugLevels.fusionBiomass(result);
        EntityPlayer ownerPlayer = owner == null ? null : world.getPlayerEntityByUUID(owner);
        if (ownerPlayer == null || bank < cost || a.getLevel() != b.getLevel() || a.getLevel() + 1 != result) return;
        bank -= cost;

        EntityBabySymbioteSlug evolved = new EntityBabySymbioteSlug(world);
        evolved.setOwnerId(owner);
        evolved.setLevel(result, true);
        evolved.setMode(a.getMode() == EntityBabySymbioteSlug.MODE_RETURN
                ? EntityBabySymbioteSlug.MODE_FOLLOW : a.getMode());
        evolved.setPositionAndRotation(cx, pos.getY() + 1.0D, cz, a.rotationYaw, 0.0F);
        if (!world.spawnEntity(evolved)) {
            bank += cost;
            return;
        }
        int oldLevel = a.getLevel();
        a.setDead();
        b.setDead();
        evolved.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 40, 3, true, false));

        ISymbiote cap = ownerPlayer.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap != null) {
            int delta = SlugLevels.slotCost(result) - 2 * SlugLevels.slotCost(oldLevel);
            cap.setHiveFollowers(Math.max(0, cap.getHiveFollowers() + delta));
            CapabilityHandler.sync(ownerPlayer);
        }
        if (world instanceof WorldServer) {
            WorldServer ws = (WorldServer) world;
            ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, cx, cy, cz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            ws.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, cx, cy, cz, 20, 0.2D, 0.2D, 0.2D, 0.15D);
            for (int i = 0; i < 24; i++) {
                double angle = i * (Math.PI * 2.0D / 24.0D);
                ws.spawnParticle(EnumParticleTypes.SMOKE_LARGE, cx, cy, cz, 0, Math.cos(angle), 0.05D, Math.sin(angle), 0.25D);
            }
        }
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 0.6F, 1.5F);
        ownerPlayer.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                "\u00a75The chamber births a " + SlugLevels.name(result) + "."), true);
        markDirty();
    }

    // ------------------------------------------------------------------ passive work

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (fusionTicks > 0) tickFusion();
        long t = world.getTotalWorldTime();
        if (t % 20 != 0 || owner == null) return;

        AxisAlignedBB area = new AxisAlignedBB(pos).grow(radius());
        // heal the owner's slugs, paid for from the bank
        if (VenomConfig.hiveCore.healCost >= 0) {
            for (EntityBabySymbioteSlug slug : world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class, area)) {
                if (!slug.isEntityAlive() || !slug.isOwnedBy(owner) || slug.getHealth() >= slug.getMaxHealth()) continue;
                if (VenomConfig.hiveCore.healCost > bank) break;
                bank -= VenomConfig.hiveCore.healCost;
                slug.heal(VenomConfig.hiveCore.healPerLevel * level);
                markDirty();
            }
        }
        // defence: intruders are slowed, weakened and, from level 3, poisoned and burned by acid
        if (level >= 2) {
            for (EntityMob mob : world.getEntitiesWithinAABB(EntityMob.class, area)) {
                if (!mob.isEntityAlive() || ThrallHelper.isHiveMember(mob)) continue;
                mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, level >= 3 ? 1 : 0));
                if (level >= 3) {
                    mob.addPotionEffect(new PotionEffect(MobEffects.POISON, 50, 0));
                    mob.attackEntityFrom(DamageSource.MAGIC, (float) (VenomConfig.hiveCore.defenseDamage * (level - 2)));
                }
            }
        }
        if (world instanceof WorldServer && t % 60 == 0) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, pos.getX() + 0.5D, pos.getY() + 1.1D,
                    pos.getZ() + 0.5D, 4, 0.3D, 0.2D, 0.3D, 0.01D);
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) tag.setUniqueId("owner", owner);
        tag.setInteger("level", level);
        tag.setInteger("bank", bank);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound slug : stored) list.appendTag(slug);
        tag.setTag("slugs", list);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasUniqueId("owner") ? tag.getUniqueId("owner") : null;
        level = Math.max(1, Math.min(4, tag.getInteger("level")));
        bank = Math.max(0, tag.getInteger("bank"));
        stored.clear();
        NBTTagList list = tag.getTagList("slugs", 10);
        for (int i = 0; i < list.tagCount(); i++) stored.add(list.getCompoundTagAt(i));
    }
}
