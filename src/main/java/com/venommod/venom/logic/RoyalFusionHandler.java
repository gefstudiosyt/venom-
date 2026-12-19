package com.venommod.venom.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.init.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.init.SoundEvents;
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
 * Royal Symbiote slug fusion (K) and Royal commands (Y). Two slugs of the same level
 * crawl together, glow, are joined by black tendrils and merge into one slug of the next
 * level. All of it is server side; hive slots are re-balanced so nothing can be duplicated.
 */
@Mod.EventBusSubscriber
public final class RoyalFusionHandler {
    private static final String[] COMMANDS = {
        "Follow me.", "Stay here.", "Protect me.", "Attack my target.", "Return to the hive."
    };

    private static final class Fusion {
        final EntityBabySymbioteSlug a;
        final EntityBabySymbioteSlug b;
        final int resultLevel;
        final int cost;
        final long startedAt;

        Fusion(EntityBabySymbioteSlug a, EntityBabySymbioteSlug b, int resultLevel, int cost, long startedAt) {
            this.a = a;
            this.b = b;
            this.resultLevel = resultLevel;
            this.cost = cost;
            this.startedAt = startedAt;
        }
    }

    private static final Map<UUID, Fusion> FUSIONS = new HashMap<UUID, Fusion>();
    private static final Map<UUID, Long> NEXT = new HashMap<UUID, Long>();

    private RoyalFusionHandler() {}

    /** True while the slug is part of a running fusion (it cannot be used for anything else). */
    public static boolean isBusy(Entity slug) {
        for (Fusion fusion : FUSIONS.values()) {
            if (fusion.a == slug || fusion.b == slug) return true;
        }
        return false;
    }

    private static void status(EntityPlayer player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    private static ISymbiote royalCap(EntityPlayer player) {
        if (player.world.isRemote || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return null;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() != SymbioteType.ROYAL) {
            status(player, "Only a Royal Symbiote can do this.");
            return null;
        }
        if (cap.getPhase().ordinal() < 10) {
            status(player, "Reach Phase 10 to command the hive.");
            return null;
        }
        return cap;
    }

    private static List<EntityBabySymbioteSlug> ownedSlugs(EntityPlayer player, double range) {
        List<EntityBabySymbioteSlug> list = new ArrayList<EntityBabySymbioteSlug>();
        for (EntityBabySymbioteSlug slug : player.world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class,
                player.getEntityBoundingBox().grow(range))) {
            if (slug.isEntityAlive() && slug.isOwnedBy(player.getUniqueID())) list.add(slug);
        }
        return list;
    }

    /** K: fuse two sluglings. Fuses the highest possible pair; sneak to fuse the lowest instead. */
    public static void fuse(EntityPlayer player, boolean lowestFirst) {
        ISymbiote cap = royalCap(player);
        if (cap == null) return;
        UUID id = player.getUniqueID();
        if (FUSIONS.containsKey(id)) {
            status(player, "A fusion is already underway.");
            return;
        }
        long now = player.world.getTotalWorldTime();
        Long next = NEXT.get(id);
        if (next != null && now < next.longValue()) {
            status(player, "The hive needs a moment to recover.");
            return;
        }

        List<EntityBabySymbioteSlug> owned = new ArrayList<EntityBabySymbioteSlug>();
        for (EntityBabySymbioteSlug slug : ownedSlugs(player, VenomConfig.hive.radius)) {
            if (!isBusy(slug)) owned.add(slug);
        }
        int[] order = lowestFirst ? new int[] {1, 2, 3} : new int[] {3, 2, 1};
        int level = 0;
        List<EntityBabySymbioteSlug> pool = new ArrayList<EntityBabySymbioteSlug>();
        for (int candidate : order) {
            pool.clear();
            for (EntityBabySymbioteSlug slug : owned) {
                if (slug.getLevel() == candidate) pool.add(slug);
            }
            if (pool.size() >= 2) {
                level = candidate;
                break;
            }
        }
        if (level == 0) {
            player.sendMessage(new TextComponentString("§5[Royal] §7We need two sluglings of the same level "
                    + "close to us. (A Royal Slug is the highest form.)"));
            return;
        }

        final EntityPlayer owner = player;
        Collections.sort(pool, (x, y) -> Double.compare(x.getDistanceSq(owner), y.getDistanceSq(owner)));
        final EntityBabySymbioteSlug first = pool.get(0);
        Collections.sort(pool, (x, y) -> Double.compare(x.getDistanceSq(first), y.getDistanceSq(first)));
        EntityBabySymbioteSlug second = pool.get(1);

        int resultLevel = level + 1;
        int delta = SlugLevels.slotCost(resultLevel) - 2 * SlugLevels.slotCost(level);
        if (delta > 0 && cap.getHiveFollowers() + delta > BondProgression.hiveCapacity(cap)) {
            status(player, "The hive has no room for a stronger slug.");
            return;
        }
        int cost = SlugLevels.fusionBiomass(resultLevel);
        if (!BiomassHandler.spend(player, cost)) {
            player.sendMessage(new TextComponentString("§5[Royal] §7Fusing needs " + cost + " biomass."));
            return;
        }

        Fusion fusion = new Fusion(first, second, resultLevel, cost, now);
        NEXT.put(id, Long.valueOf(now + VenomConfig.royal.fusionCooldownTicks));
        if (VenomConfig.royal.fusionTicks <= 0) {
            finish(player, fusion);
            return;
        }
        FUSIONS.put(id, fusion);
        player.world.playSound(null, first.posX, first.posY, first.posZ,
                ModSounds.SYMBIOTE_WHISPER, SoundCategory.NEUTRAL, 1.0F, 0.7F);
        status(player, "The sluglings begin to fuse...");
    }

    /** Y: cycles the hive command. Applies to Royal Slugs, who pass it on to weaker sluglings. */
    public static void cycleCommand(EntityPlayer player) {
        ISymbiote cap = royalCap(player);
        if (cap == null) return;
        List<EntityBabySymbioteSlug> owned = ownedSlugs(player, VenomConfig.royal.commandRange);
        if (owned.isEmpty()) {
            status(player, "You have no sluglings to command.");
            return;
        }
        List<EntityBabySymbioteSlug> targets = new ArrayList<EntityBabySymbioteSlug>();
        for (EntityBabySymbioteSlug slug : owned) {
            if (slug.getLevel() >= 4) targets.add(slug);
        }
        if (targets.isEmpty()) targets = owned;
        int next = (targets.get(0).getMode() + 1) % COMMANDS.length;
        for (EntityBabySymbioteSlug slug : targets) slug.setMode(next);
        player.sendMessage(new TextComponentString("§5[Royal] §fHive command: " + COMMANDS[next]));
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote) return;
        Fusion fusion = FUSIONS.get(player.getUniqueID());
        if (fusion != null) tick(player, fusion);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.player.getUniqueID();
        Fusion fusion = FUSIONS.remove(id);
        if (fusion != null) BiomassHandler.add(event.player, fusion.cost);
        NEXT.remove(id);
    }

    private static void tick(EntityPlayer player, Fusion fusion) {
        World world = player.world;
        EntityBabySymbioteSlug a = fusion.a;
        EntityBabySymbioteSlug b = fusion.b;
        if (!player.isEntityAlive() || !valid(player, a, world) || !valid(player, b, world)) {
            abort(player, fusion, "The fusion collapsed.");
            return;
        }
        long elapsed = world.getTotalWorldTime() - fusion.startedAt;
        int total = VenomConfig.royal.fusionTicks;
        a.setAttackTarget(null);
        b.setAttackTarget(null);

        double mx = (a.posX + b.posX) / 2.0D;
        double my = (a.posY + b.posY) / 2.0D;
        double mz = (a.posZ + b.posZ) / 2.0D;
        if (elapsed < total / 2 && a.getDistanceSq(b) > 1.0D) {
            // Phase 1: they move toward each other.
            if (elapsed % 5 == 0) {
                a.getNavigator().tryMoveToXYZ(mx, my, mz, 1.6D);
                b.getNavigator().tryMoveToXYZ(mx, my, mz, 1.6D);
            }
        } else {
            // Phase 2: lifted off the ground, spinning around each other, pulled tighter as the fusion nears its end.
            double progress = Math.min(1.0D, (elapsed - total / 2.0D) / Math.max(1.0D, total / 2.0D));
            double gap = (0.3D + 0.1D * fusion.resultLevel) * (1.0D - 0.85D * progress * progress);
            double spin = elapsed * (0.25D + 0.35D * progress);
            double lift = Math.sin(Math.min(1.0D, progress * 1.4D) * Math.PI * 0.5D) * 0.7D;
            a.setPositionAndUpdate(mx + Math.cos(spin) * gap, my + lift, mz + Math.sin(spin) * gap);
            b.setPositionAndUpdate(mx - Math.cos(spin) * gap, my + lift, mz - Math.sin(spin) * gap);
            a.motionX = 0.0D;
            a.motionY = 0.0D;
            a.motionZ = 0.0D;
            b.motionX = 0.0D;
            b.motionY = 0.0D;
            b.motionZ = 0.0D;
            a.fallDistance = 0.0F;
            b.fallDistance = 0.0F;
            if (world instanceof WorldServer && elapsed % 2 == 0) {
                // a rising spiral of black wisps around the pair, tighter and faster as it builds
                WorldServer server = (WorldServer) world;
                for (int i = 0; i < 2 + fusion.resultLevel; i++) {
                    double angle = spin * 1.5D + i * (Math.PI * 2.0D / (2 + fusion.resultLevel));
                    double radius = 0.9D * (1.0D - 0.6D * progress);
                    server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, mx + Math.cos(angle) * radius,
                            my + lift + 0.2D + progress * 0.8D, mz + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (elapsed % 10 == 0) {
                world.playSound(null, mx, my, mz, SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.NEUTRAL,
                        0.8F, 0.5F + (float) progress * 0.9F);
            }
        }
        if (elapsed % 5 == 0) {
            a.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 12, 0, true, false));
            b.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 12, 0, true, false));
        }
        if (world instanceof WorldServer && elapsed % 2 == 0) {
            WorldServer server = (WorldServer) world;
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0D;
                server.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, a.posX + (b.posX - a.posX) * t,
                        a.posY + 0.25D + (b.posY - a.posY) * t, a.posZ + (b.posZ - a.posZ) * t,
                        1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            server.spawnParticle(EnumParticleTypes.SPELL_WITCH, a.posX, a.posY + 0.3D, a.posZ, 2, 0.1D, 0.1D, 0.1D, 0.02D);
            server.spawnParticle(EnumParticleTypes.SPELL_WITCH, b.posX, b.posY + 0.3D, b.posZ, 2, 0.1D, 0.1D, 0.1D, 0.02D);
        }
        if (elapsed >= total) finish(player, fusion);
    }

    private static boolean valid(EntityPlayer player, EntityBabySymbioteSlug slug, World world) {
        return slug.isEntityAlive() && slug.world == world && slug.isOwnedBy(player.getUniqueID());
    }

    private static void finish(EntityPlayer player, Fusion fusion) {
        UUID id = player.getUniqueID();
        FUSIONS.remove(id);
        World world = player.world;
        EntityBabySymbioteSlug a = fusion.a;
        EntityBabySymbioteSlug b = fusion.b;
        if (!valid(player, a, world) || !valid(player, b, world)
                || a.getLevel() != b.getLevel() || a.getLevel() + 1 != fusion.resultLevel) {
            BiomassHandler.add(player, fusion.cost);
            return;
        }

        double mx = (a.posX + b.posX) / 2.0D;
        double my = Math.min(a.posY, b.posY);
        double mz = (a.posZ + b.posZ) / 2.0D;
        EntityBabySymbioteSlug evolved = new EntityBabySymbioteSlug(world);
        evolved.setOwnerId(id);
        evolved.setLevel(fusion.resultLevel, true);
        evolved.setMode(a.getMode() == EntityBabySymbioteSlug.MODE_RETURN
                ? EntityBabySymbioteSlug.MODE_FOLLOW : a.getMode());
        evolved.setPositionAndRotation(mx, my, mz, a.rotationYaw, 0.0F);
        if (!world.spawnEntity(evolved)) {
            BiomassHandler.add(player, fusion.cost);
            player.sendMessage(new TextComponentString("§5[Royal] §7There is no room for the fused slug."));
            return;
        }
        a.setDead();
        b.setDead();

        if (world instanceof WorldServer) {
            WorldServer server = (WorldServer) world;
            // flash, then a ring of black spreading outwards
            server.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, mx, my + 0.5D, mz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            server.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, mx, my + 0.5D, mz, 20, 0.2D, 0.2D, 0.2D, 0.15D);
            for (int ring = 0; ring < 24; ring++) {
                double angle = ring * (Math.PI * 2.0D / 24.0D);
                server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, mx, my + 0.3D, mz, 0,
                        Math.cos(angle), 0.05D, Math.sin(angle), 0.25D);
            }
            server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, mx, my + 0.4D, mz, 25, 0.3D, 0.3D, 0.3D, 0.03D);
            server.spawnParticle(EnumParticleTypes.SPELL_WITCH, mx, my + 0.4D, mz, 30, 0.4D, 0.3D, 0.4D, 0.05D);
        }
        world.playSound(null, mx, my, mz, ModSounds.SYMBIOTE_BOND, SoundCategory.NEUTRAL, 1.0F, 0.6F);
        world.playSound(null, mx, my, mz, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.NEUTRAL, 0.5F, 1.6F);
        evolved.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 40, 3, true, false)); // the new body hardens

        // Re-balance the hive slots (normally unchanged: 2 x cost(level) = cost(level + 1)).
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        int delta = SlugLevels.slotCost(fusion.resultLevel) - 2 * SlugLevels.slotCost(a.getLevel());
        cap.setHiveFollowers(Math.max(0, cap.getHiveFollowers() + delta));
        CapabilityHandler.sync(player);

        String name = SlugLevels.name(fusion.resultLevel);
        player.sendMessage(new TextComponentString((fusion.resultLevel >= 4 ? "§6" : "§5")
                + "[Royal] §fTwo sluglings merged into a " + name + "!"
                + (fusion.resultLevel >= 4 ? " Long live the Royal Slug." : "")));
    }

    private static void abort(EntityPlayer player, Fusion fusion, String reason) {
        FUSIONS.remove(player.getUniqueID());
        BiomassHandler.add(player, fusion.cost);
        if (player.isEntityAlive()) {
            player.sendMessage(new TextComponentString("§5[Royal] §7" + reason + " Biomass refunded."));
        }
    }
}
