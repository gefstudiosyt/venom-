package com.venommod.venom.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.entity.EntitySymbiote;
import com.venommod.venom.entity.EntitySymbioteSlug;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Creature takeover (N at Phase 10). The sluglings have to physically reach the target,
 * crawl onto it and hold on while a progress timer runs; only then does it join the hive.
 * Each slug counts for its level (a level 2 slug is worth 2, and so on). Small creatures
 * need 1 point, medium 2, large 3, and bosses 4 (which requires a level 4 Royal Slug).
 */
@Mod.EventBusSubscriber
public final class TakeoverHandler {
    public static final String SLOTS_TAG = "VenomThrallSlots";

    private static final class Task {
        final EntityLiving target;
        final List<EntityBabySymbioteSlug> slugs;
        final int required;
        final long startedAt;
        double progress;

        Task(EntityLiving target, List<EntityBabySymbioteSlug> slugs, int required, long startedAt) {
            this.target = target;
            this.slugs = slugs;
            this.required = required;
            this.startedAt = startedAt;
        }

        int value() {
            int total = 0;
            for (EntityBabySymbioteSlug slug : slugs) total += SlugLevels.takeoverValue(slug.getLevel());
            return total;
        }
    }

    private static final Map<UUID, Task> TASKS = new HashMap<UUID, Task>();

    private TakeoverHandler() {}

    /** Takeover points needed: 1 small, 2 medium, 3 large, 4 boss-class. */
    public static int requiredValue(EntityLivingBase target) {
        boolean boss = !target.isNonBoss();
        double effective = target.getMaxHealth() * VenomConfig.hive.takeoverDifficultyPercent / 100.0D;
        if (!boss) {
            if (effective <= VenomConfig.hive.smallHealth) return 1;
            if (effective <= VenomConfig.hive.mediumHealth) return 2;
            if (effective <= VenomConfig.hive.largeHealth) return 3;
        }
        return 4;
    }

    private static boolean eligible(EntityLiving candidate) {
        if (!candidate.isEntityAlive() || ThrallHelper.isThrall(candidate)) return false;
        if (candidate instanceof EntityBabySymbioteSlug || candidate instanceof EntitySymbioteSlug
                || candidate instanceof EntitySymbiote) return false;
        if (candidate instanceof EntityTameable && ((EntityTameable) candidate).isTamed()) return false;
        if (candidate instanceof AbstractHorse && ((AbstractHorse) candidate).isTame()) return false;
        for (Task task : TASKS.values()) {
            if (task.target == candidate) return false;
        }
        return true;
    }

    private static void status(EntityPlayer player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    private static String voice(ISymbiote cap) {
        return "§5[" + cap.getType().getDisplayName() + "] §7";
    }

    public static void start(EntityPlayer player) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getPhase().ordinal() < 10) {
            status(player, "Reach Phase 10 to command the hive.");
            return;
        }
        if (TASKS.containsKey(player.getUniqueID())) {
            status(player, "The sluglings are already working on a creature.");
            return;
        }
        if (!cap.isSuitActive() || cap.getMindControlCooldown() > 0) {
            status(player, "Activate the suit and let the hive recover first.");
            return;
        }

        EntityLiving target = null;
        double closest = Double.MAX_VALUE;
        for (EntityLiving candidate : player.world.getEntitiesWithinAABB(
                EntityLiving.class, player.getEntityBoundingBox().grow(VenomConfig.hive.takeoverRange))) {
            if (!eligible(candidate)) continue;
            double distance = player.getDistanceSq(candidate);
            if (distance < closest) {
                closest = distance;
                target = candidate;
            }
        }
        if (target == null) {
            status(player, "No suitable creature is close enough.");
            return;
        }

        int required = requiredValue(target);
        boolean needsRoyal = required >= 4;
        if (needsRoyal && !VenomConfig.hive.allowBosses && !VenomConfig.royal.bossTakeover) {
            player.sendMessage(new TextComponentString(voice(cap) + "The " + target.getName()
                    + " is too powerful for the hive to take."));
            return;
        }

        final EntityLiving chosen = target;
        List<EntityBabySymbioteSlug> owned = new ArrayList<EntityBabySymbioteSlug>();
        for (EntityBabySymbioteSlug slug : player.world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class,
                target.getEntityBoundingBox().grow(VenomConfig.hive.slugRange))) {
            if (slug.isEntityAlive() && slug.isOwnedBy(player.getUniqueID()) && !RoyalFusionHandler.isBusy(slug)) {
                owned.add(slug);
            }
        }
        // Weakest first (so the strong ones are not wasted), nearest first within a level.
        Collections.sort(owned, (a, b) -> a.getLevel() != b.getLevel()
                ? Integer.compare(a.getLevel(), b.getLevel())
                : Double.compare(a.getDistanceSq(chosen), b.getDistanceSq(chosen)));

        List<EntityBabySymbioteSlug> assigned = new ArrayList<EntityBabySymbioteSlug>();
        int value = 0;
        if (needsRoyal && !VenomConfig.hive.allowBosses) {
            for (EntityBabySymbioteSlug slug : owned) {
                if (slug.getLevel() >= 4) {
                    assigned.add(slug);
                    value = SlugLevels.takeoverValue(slug.getLevel());
                    break;
                }
            }
            if (assigned.isEmpty()) {
                player.sendMessage(new TextComponentString(voice(cap) + "The " + target.getName()
                        + " is too mighty. Only a Royal Slug can take it."));
                return;
            }
        } else {
            for (EntityBabySymbioteSlug slug : owned) {
                if (value >= required) break;
                assigned.add(slug);
                value += SlugLevels.takeoverValue(slug.getLevel());
            }
        }
        if (value < required) {
            player.sendMessage(new TextComponentString(voice(cap) + "The " + target.getName() + " needs "
                    + required + " takeover points of sluglings nearby (a level 2 slug counts 2, and so on); "
                    + "we only have " + value + "."));
            return;
        }

        TASKS.put(player.getUniqueID(), new Task(target, assigned, required, player.world.getTotalWorldTime()));
        cap.setMindControlCooldown(VenomConfig.hive.mindControlCooldownTicks);
        CapabilityHandler.sync(player);
        player.world.playSound(null, target.posX, target.posY, target.posZ,
                ModSounds.SYMBIOTE_BOND, SoundCategory.PLAYERS, 1.0F, 0.5F);
        player.sendMessage(new TextComponentString("§5[" + cap.getType().getDisplayName()
                + "] §fThe sluglings swarm the " + target.getName() + " (" + required + " points needed)."));
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote) return;
        Task task = TASKS.get(player.getUniqueID());
        if (task != null) tick(player, task);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Task task = TASKS.remove(event.player.getUniqueID());
        if (task != null) release(task);
    }

    private static void tick(EntityPlayer player, Task task) {
        World world = player.world;
        EntityLiving target = task.target;

        if (!player.isEntityAlive()) {
            abort(player, task, null);
            return;
        }
        if (!target.isEntityAlive() || target.world != world) {
            abort(player, task, "The creature died before the hive could claim it.");
            return;
        }
        Iterator<EntityBabySymbioteSlug> it = task.slugs.iterator();
        while (it.hasNext()) {
            EntityBabySymbioteSlug slug = it.next();
            if (!slug.isEntityAlive() || slug.world != world) it.remove();
        }
        if (task.value() < task.required) {
            abort(player, task, "Too many sluglings were lost. The takeover failed.");
            return;
        }
        long elapsed = world.getTotalWorldTime() - task.startedAt;
        if (elapsed > VenomConfig.hive.takeoverMaxTicks) {
            abort(player, task, "The sluglings could not hold on in time.");
            return;
        }

        // Pin the target down while the sluglings work.
        target.setAttackTarget(null);
        if (elapsed % 5 == 0) {
            target.getNavigator().clearPath();
            target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 12, 6, true, false));
        }

        int latchedValue = 0;
        for (int i = 0; i < task.slugs.size(); i++) {
            EntityBabySymbioteSlug slug = task.slugs.get(i);
            slug.setAttackTarget(null);
            if (slug.getDistanceSq(target) <= 6.25D + target.width * target.width) {
                latchedValue += SlugLevels.takeoverValue(slug.getLevel());
                double angle = Math.PI * 2.0D * i / task.slugs.size() + elapsed * 0.15D;
                double radius = target.width * 0.55D + 0.1D + slug.width * 0.5D;
                double y = target.posY + target.height * (0.35D + 0.15D * (i % 3));
                slug.setPositionAndUpdate(target.posX + Math.cos(angle) * radius, y,
                        target.posZ + Math.sin(angle) * radius);
                slug.motionX = 0.0D;
                slug.motionY = 0.0D;
                slug.motionZ = 0.0D;
                slug.fallDistance = 0.0F;
            } else if (elapsed % 5 == 0) {
                slug.getNavigator().tryMoveToEntityLiving(target, 1.4D);
            }
        }
        task.progress += Math.min(1.0D, (double) latchedValue / task.required);

        if (world instanceof WorldServer && elapsed % 4 == 0) {
            WorldServer server = (WorldServer) world;
            server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, target.posX, target.posY + target.height * 0.6D,
                    target.posZ, 3, target.width * 0.4D, target.height * 0.3D, target.width * 0.4D, 0.01D);
            if (latchedValue > 0) {
                server.spawnParticle(EnumParticleTypes.SPELL_WITCH, target.posX, target.posY + target.height * 0.5D,
                        target.posZ, 4, target.width * 0.4D, target.height * 0.3D, target.width * 0.4D, 0.02D);
            }
        }
        if (elapsed % 40 == 20) {
            world.playSound(null, target.posX, target.posY, target.posZ,
                    ModSounds.SYMBIOTE_WHISPER, SoundCategory.HOSTILE, 0.8F, 0.6F);
        }
        int percent = (int) Math.min(100.0D, task.progress * 100.0D / Math.max(1, VenomConfig.hive.takeoverTicks));
        if (elapsed % 10 == 0) {
            status(player, "Takeover: " + percent + "%" + (latchedValue < task.required ? " (sluglings closing in)" : ""));
        }
        if (task.progress >= VenomConfig.hive.takeoverTicks) {
            complete(player, task);
        }
    }

    private static void complete(EntityPlayer player, Task task) {
        TASKS.remove(player.getUniqueID());
        EntityLiving target = task.target;
        long until = VenomConfig.hive.thrallDurationTicks == 0
                ? 0L : player.world.getTotalWorldTime() + VenomConfig.hive.thrallDurationTicks;
        ThrallHelper.mark(target, player.getUniqueID(), until);
        target.getEntityData().setInteger(SLOTS_TAG, task.required);
        target.setAttackTarget(null);
        target.setRevengeTarget(null);
        target.getNavigator().clearPath();
        target.removePotionEffect(MobEffects.SLOWNESS);

        World world = player.world;
        int freedSlots = 0;
        for (EntityBabySymbioteSlug slug : task.slugs) {
            freedSlots += SlugLevels.slotCost(slug.getLevel());
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_NORMAL, slug.posX, slug.posY + 0.2D,
                        slug.posZ, 10, 0.2D, 0.2D, 0.2D, 0.02D);
            }
            slug.setDead();
        }
        if (world instanceof WorldServer) {
            WorldServer server = (WorldServer) world;
            server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, target.posX, target.posY + target.height * 0.5D,
                    target.posZ, 30, target.width * 0.5D, target.height * 0.4D, target.width * 0.5D, 0.03D);
            server.spawnParticle(EnumParticleTypes.SPELL_WITCH, target.posX, target.posY + target.height * 0.5D,
                    target.posZ, 25, target.width * 0.5D, target.height * 0.4D, target.width * 0.5D, 0.05D);
        }
        world.playSound(null, target.posX, target.posY, target.posZ,
                ModSounds.SYMBIOTE_BOND, SoundCategory.HOSTILE, 1.0F, 0.8F);

        if (player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
            // The merged sluglings free their slots; the creature takes slots equal to its points.
            cap.setHiveFollowers(Math.max(0, cap.getHiveFollowers() - freedSlots + task.required));
            CapabilityHandler.sync(player);
            player.sendMessage(new TextComponentString("§5[" + cap.getType().getDisplayName()
                    + "] §fThe " + target.getName() + " is ours now. Sluglings merged: " + task.slugs.size()
                    + ". Hive slots: " + cap.getHiveFollowers() + "/" + BondProgression.hiveCapacity(cap) + "."));
        }
    }

    private static void abort(EntityPlayer player, Task task, String reason) {
        TASKS.remove(player.getUniqueID());
        release(task);
        if (reason != null && player.isEntityAlive()) {
            player.sendMessage(new TextComponentString("§5[Venom] §7" + reason));
        }
    }

    /** Frees a target that was being held. */
    private static void release(Task task) {
        if (task.target.isEntityAlive()) {
            task.target.removePotionEffect(MobEffects.SLOWNESS);
        }
    }
}
