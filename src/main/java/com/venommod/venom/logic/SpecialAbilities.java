package com.venommod.venom.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The selectable special abilities. Z chooses one (sneak + Z goes back), X uses it.
 * Every ability has its own cooldown, bond phase and biomass cost in the config.
 * State lives on the server only and is forgotten when the player logs out.
 */
@Mod.EventBusSubscriber
public final class SpecialAbilities {
    public enum Ability {
        TENDRIL_GRAB("Tendril Grab"),
        TENDRIL_SLAM("Tendril Slam"),
        SHIELD("Symbiote Shield"),
        CLAWS("Symbiote Claws"),
        PREDATOR_SENSE("Predator Sense"),
        CAMOUFLAGE("Camouflage"),
        DEVOUR("Devour"),
        HIVE_RUSH("Hive Rush");

        public final String title;

        Ability(String title) {
            this.title = title;
        }
    }

    private static final Ability[] ABILITIES = Ability.values();
    private static final Map<UUID, Integer> SELECTED = new HashMap<UUID, Integer>();
    private static final Map<UUID, long[]> READY = new HashMap<UUID, long[]>();
    private static final Map<UUID, Long> CLAWS_UNTIL = new HashMap<UUID, Long>();
    private static final Map<UUID, Long> CAMO_UNTIL = new HashMap<UUID, Long>();
    private static final List<Slam> SLAMS = new ArrayList<Slam>();

    private SpecialAbilities() {}

    private static final class Slam {
        final EntityPlayer owner;
        final EntityLivingBase target;
        int age;

        Slam(EntityPlayer owner, EntityLivingBase target) {
            this.owner = owner;
            this.target = target;
        }
    }

    // ------------------------------------------------------------------ config helpers

    private static int at(int[] values, int index, int fallback) {
        return values != null && index >= 0 && index < values.length ? values[index] : fallback;
    }

    private static int unlock(Ability a) {
        return Math.max(0, Math.min(10, at(VenomConfig.special.unlockPhase, a.ordinal(), 3)));
    }

    private static int cooldown(Ability a) {
        return Math.max(0, at(VenomConfig.special.cooldownTicks, a.ordinal(), 200));
    }

    private static int cost(Ability a) {
        return Math.max(0, at(VenomConfig.special.biomassCost, a.ordinal(), 0));
    }

    private static ISymbiote cap(EntityPlayer player) {
        return player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                ? player.getCapability(CapabilityHandler.SYMBIOTE, null) : null;
    }

    private static void say(EntityPlayer player, String message) {
        player.sendStatusMessage(new TextComponentString(message), true);
    }

    private static int selected(EntityPlayer player) {
        Integer value = SELECTED.get(player.getUniqueID());
        return value == null ? 0 : Math.max(0, Math.min(ABILITIES.length - 1, value.intValue()));
    }

    private static long[] readyTimes(EntityPlayer player) {
        long[] ready = READY.get(player.getUniqueID());
        if (ready == null) {
            ready = new long[ABILITIES.length];
            READY.put(player.getUniqueID(), ready);
        }
        return ready;
    }

    private static boolean active(Map<UUID, Long> map, EntityPlayer player) {
        Long until = map.get(player.getUniqueID());
        if (until == null) return false;
        if (player.world.getTotalWorldTime() < until.longValue()) return true;
        map.remove(player.getUniqueID());
        return false;
    }

    // ------------------------------------------------------------------ choosing and using

    /** Z: show and select the next (or, while sneaking, the previous) ability. */
    public static void cycle(EntityPlayer player) {
        if (player.world.isRemote) return;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;
        if (!VenomConfig.special.enabled) {
            say(player, "Special abilities are turned off in the config.");
            return;
        }
        int count = ABILITIES.length;
        int next = (selected(player) + (player.isSneaking() ? count - 1 : 1)) % count;
        SELECTED.put(player.getUniqueID(), Integer.valueOf(next));
        Ability a = ABILITIES[next];

        StringBuilder text = new StringBuilder("§5Ability: §f").append(a.title);
        int need = unlock(a);
        if (cap.getPhase().ordinal() < need) {
            text.append(" §7(needs Phase ").append(need).append(")");
        } else {
            long wait = readyTimes(player)[a.ordinal()] - player.world.getTotalWorldTime();
            if (wait > 0) text.append(" §7(").append((wait + 19) / 20).append("s)");
            if (cost(a) > 0 && VenomConfig.biomass.enabled) text.append(" §7[").append(cost(a)).append(" biomass]");
        }
        say(player, text.toString());
    }

    /** X: use the selected ability. */
    public static void use(EntityPlayer player) {
        if (player.world.isRemote) return;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;
        if (!VenomConfig.special.enabled) {
            say(player, "Special abilities are turned off in the config.");
            return;
        }
        Ability a = ABILITIES[selected(player)];
        if (!cap.isSuitActive()) {
            say(player, "The suit must be on to use " + a.title + ".");
            return;
        }
        int need = unlock(a);
        if (cap.getPhase().ordinal() < need) {
            say(player, a.title + " needs bond Phase " + need + ".");
            return;
        }
        long now = player.world.getTotalWorldTime();
        long[] ready = readyTimes(player);
        if (now < ready[a.ordinal()]) {
            say(player, a.title + " is recovering (" + ((ready[a.ordinal()] - now + 19) / 20) + "s).");
            return;
        }
        int price = cost(a);
        if (price > 0 && !BiomassHandler.spend(player, price)) {
            say(player, "Not enough biomass for " + a.title + " (" + price + ").");
            return;
        }
        boolean done = run(player, a);
        if (!done) {
            if (price > 0) BiomassHandler.add(player, price);
            return;
        }
        ready[a.ordinal()] = now + cooldown(a);
    }

    private static boolean run(EntityPlayer player, Ability a) {
        switch (a) {
            case TENDRIL_GRAB: return grab(player);
            case TENDRIL_SLAM: return slam(player);
            case SHIELD: return shield(player);
            case CLAWS: return claws(player);
            case PREDATOR_SENSE: return sense(player);
            case CAMOUFLAGE: return camouflage(player);
            case DEVOUR: return devour(player);
            case HIVE_RUSH: return rush(player);
            default: return false;
        }
    }

    // ------------------------------------------------------------------ targeting

    /** The nearest living creature on the line of sight (not through walls), or null. */
    private static EntityLivingBase lookTarget(EntityPlayer player, double range) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        Vec3d end = eye.add(look.x * range, look.y * range, look.z * range);
        RayTraceResult blockHit = player.world.rayTraceBlocks(eye, end, false, true, false);
        double limit = blockHit != null ? blockHit.hitVec.distanceTo(eye) : range;

        EntityLivingBase best = null;
        double bestDistance = limit;
        AxisAlignedBB search = player.getEntityBoundingBox()
                .expand(look.x * range, look.y * range, look.z * range).grow(1.0D);
        for (EntityLivingBase entity : player.world.getEntitiesWithinAABB(EntityLivingBase.class, search)) {
            if (entity == player || !entity.isEntityAlive() || ThrallHelper.isHiveMember(entity)) continue;
            AxisAlignedBB box = entity.getEntityBoundingBox().grow(0.3D);
            double distance;
            if (box.contains(eye)) {
                distance = 0.0D;
            } else {
                RayTraceResult hit = box.calculateIntercept(eye, end);
                if (hit == null) continue;
                distance = eye.distanceTo(hit.hitVec);
            }
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    private static EntityLivingBase nearestHostile(EntityPlayer player, double radius) {
        EntityLivingBase best = null;
        double closest = radius * radius;
        for (EntityMob mob : player.world.getEntitiesWithinAABB(EntityMob.class, player.getEntityBoundingBox().grow(radius))) {
            if (!mob.isEntityAlive() || ThrallHelper.isHiveMember(mob)) continue;
            double d = player.getDistanceSq(mob);
            if (d < closest) {
                closest = d;
                best = mob;
            }
        }
        return best;
    }

    private static void tendrilLine(EntityPlayer player, Entity target) {
        if (!(player.world instanceof WorldServer)) return;
        WorldServer ws = (WorldServer) player.world;
        Vec3d from = new Vec3d(player.posX, player.posY + player.getEyeHeight() - 0.3D, player.posZ);
        Vec3d to = new Vec3d(target.posX, target.posY + target.height * 0.5D, target.posZ);
        Vec3d delta = to.subtract(from);
        double length = delta.length();
        if (length < 0.01D) return;
        for (double d = 0.0D; d < length; d += 0.6D) {
            double t = d / length;
            ws.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, from.x + delta.x * t, from.y + delta.y * t,
                    from.z + delta.z * t, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void burst(EntityPlayer player, EnumParticleTypes type, double x, double y, double z, int count, double spread) {
        if (player.world instanceof WorldServer) {
            ((WorldServer) player.world).spawnParticle(type, x, y, z, count, spread, spread * 0.6D, spread, 0.02D);
        }
    }

    private static void sound(EntityPlayer player, net.minecraft.util.SoundEvent event, float pitch) {
        player.world.playSound(null, player.posX, player.posY, player.posZ, event, SoundCategory.PLAYERS, 1.0F, pitch);
    }

    // ------------------------------------------------------------------ abilities

    private static boolean grab(EntityPlayer player) {
        EntityLivingBase target = lookTarget(player, VenomConfig.special.grabRange);
        if (target == null) {
            say(player, "No target in sight.");
            return false;
        }
        target.attackEntityFrom(DamageSource.causePlayerDamage(player), (float) VenomConfig.special.grabDamage);
        if (target.isNonBoss()) {
            Vec3d pull = new Vec3d(player.posX - target.posX, player.posY + 0.5D - target.posY, player.posZ - target.posZ);
            double length = pull.length();
            if (length > 0.001D) {
                double speed = Math.min(VenomConfig.special.grabPull, 0.35D + length * 0.12D);
                target.motionX = pull.x / length * speed;
                target.motionY = pull.y / length * speed + 0.25D;
                target.motionZ = pull.z / length * speed;
                target.velocityChanged = true;
            }
            target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
        }
        tendrilLine(player, target);
        sound(player, SoundEvents.ENTITY_SLIME_JUMP, 0.6F);
        return true;
    }

    private static boolean slam(EntityPlayer player) {
        EntityLivingBase target = lookTarget(player, VenomConfig.special.slamRange);
        if (target == null) {
            say(player, "No target in sight.");
            return false;
        }
        tendrilLine(player, target);
        if (!target.isNonBoss()) {
            target.attackEntityFrom(DamageSource.causePlayerDamage(player),
                    (float) (VenomConfig.special.slamDamage * VenomConfig.special.slamBossPercent / 100.0D));
            shockwave(player, target);
            return true;
        }
        target.motionX *= 0.2D;
        target.motionZ *= 0.2D;
        target.motionY = 1.0D;
        target.velocityChanged = true;
        SLAMS.add(new Slam(player, target));
        sound(player, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.5F);
        return true;
    }

    private static void shockwave(EntityPlayer owner, EntityLivingBase center) {
        double radius = VenomConfig.special.slamShockRadius;
        burst(owner, EnumParticleTypes.EXPLOSION_LARGE, center.posX, center.posY + 0.2D, center.posZ, 1, 0.0D);
        burst(owner, EnumParticleTypes.SMOKE_LARGE, center.posX, center.posY + 0.3D, center.posZ, 24, radius * 0.4D);
        owner.world.playSound(null, center.posX, center.posY, center.posZ,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.8F, 0.7F);
        if (radius <= 0.0D || VenomConfig.special.slamShockDamage <= 0.0D) return;
        for (EntityLivingBase other : owner.world.getEntitiesWithinAABB(EntityLivingBase.class,
                center.getEntityBoundingBox().grow(radius))) {
            if (other == center || other == owner || !other.isEntityAlive() || ThrallHelper.isHiveMember(other)) continue;
            other.attackEntityFrom(DamageSource.causePlayerDamage(owner), (float) VenomConfig.special.slamShockDamage);
            other.knockBack(owner, 0.8F, owner.posX - other.posX, owner.posZ - other.posZ);
        }
    }

    private static boolean shield(EntityPlayer player) {
        int ticks = VenomConfig.special.shieldTicks;
        player.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, ticks, VenomConfig.special.shieldAbsorptionLevel));
        player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, ticks, 0, true, false));
        burst(player, EnumParticleTypes.SMOKE_LARGE, player.posX, player.posY + 1.0D, player.posZ, 30, 0.5D);
        sound(player, SoundEvents.ITEM_SHIELD_BLOCK, 0.7F);
        say(player, "The symbiote hardens around you.");
        return true;
    }

    private static boolean claws(EntityPlayer player) {
        CLAWS_UNTIL.put(player.getUniqueID(),
                Long.valueOf(player.world.getTotalWorldTime() + VenomConfig.special.clawsTicks));
        burst(player, EnumParticleTypes.CRIT, player.posX, player.posY + 1.0D, player.posZ, 20, 0.5D);
        sound(player, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.6F);
        say(player, "Claws extended.");
        return true;
    }

    private static boolean sense(EntityPlayer player) {
        double range = VenomConfig.special.senseRange;
        int count = 0;
        for (EntityLivingBase entity : player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(range))) {
            if (entity == player || !entity.isEntityAlive() || ThrallHelper.isHiveMember(entity)
                    || player.getDistanceSq(entity) > range * range) continue;
            entity.addPotionEffect(new PotionEffect(MobEffects.GLOWING, VenomConfig.special.senseTicks, 0, true, false));
            count++;
        }
        if (count == 0) {
            say(player, "Nothing stirs nearby.");
            return false;
        }
        sound(player, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5F);
        say(player, "Predator Sense: " + count + (count == 1 ? " heartbeat." : " heartbeats."));
        return true;
    }

    private static boolean camouflage(EntityPlayer player) {
        int ticks = VenomConfig.special.camouflageTicks;
        player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, ticks, 0, true, false));
        CAMO_UNTIL.put(player.getUniqueID(), Long.valueOf(player.world.getTotalWorldTime() + ticks));
        burst(player, EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ, 25, 0.4D);
        sound(player, SoundEvents.ENTITY_ENDERMEN_TELEPORT, 1.4F);
        say(player, VenomConfig.special.camouflageBreaksOnAttack
                ? "You blend into the dark. Attacking breaks it." : "You blend into the dark.");
        return true;
    }

    private static void endCamouflage(EntityPlayer player) {
        CAMO_UNTIL.remove(player.getUniqueID());
        player.removePotionEffect(MobEffects.INVISIBILITY);
        say(player, "Your cover is broken.");
    }

    private static boolean devour(EntityPlayer player) {
        EntityLivingBase target = lookTarget(player, VenomConfig.special.devourRange);
        if (target == null) {
            say(player, "Nothing close enough to devour.");
            return false;
        }
        boolean boss = !target.isNonBoss();
        boolean weak = !boss && target.getHealth() <= target.getMaxHealth() * VenomConfig.special.devourThresholdPercent / 100.0F;
        String name = target.getName();
        target.hurtResistantTime = 0;
        if (weak) {
            target.attackEntityFrom(DamageSource.causePlayerDamage(player), 1000.0F);
        } else {
            target.attackEntityFrom(DamageSource.causePlayerDamage(player), (float) VenomConfig.special.devourWeakDamage);
        }
        sound(player, SoundEvents.ENTITY_GENERIC_EAT, 0.4F);
        burst(player, EnumParticleTypes.SMOKE_LARGE, target.posX, target.posY + target.height * 0.5D, target.posZ, 20, 0.4D);
        if (weak && !target.isEntityAlive()) {
            player.heal((float) VenomConfig.special.devourHeal);
            BiomassHandler.add(player, VenomConfig.special.devourBiomass);
            say(player, "Devoured " + name + ".");
        } else if (weak) {
            say(player, name + " resisted being devoured.");
        } else {
            say(player, name + " is too strong. Weaken it below " + VenomConfig.special.devourThresholdPercent + "% health first.");
        }
        return true;
    }

    private static boolean rush(EntityPlayer player) {
        EntityLivingBase target = lookTarget(player, 48.0D);
        if (target == null) target = HiveMindHandler.pickThreat(player);
        if (target == null) target = nearestHostile(player, 24.0D);
        if (target == null) {
            say(player, "The hive has nothing to rush.");
            return false;
        }
        double range = VenomConfig.special.rushRange;
        long until = player.world.getTotalWorldTime() + VenomConfig.special.rushTicks;
        int count = 0;
        for (EntityLiving member : player.world.getEntitiesWithinAABB(EntityLiving.class,
                player.getEntityBoundingBox().grow(range))) {
            if (member == target || !member.isEntityAlive()) continue;
            boolean slug = member instanceof EntityBabySymbioteSlug;
            if (!(slug || ThrallHelper.isThrall(member)) || !ThrallHelper.isOwnedBy(member, player.getUniqueID())) continue;
            if (slug) {
                if (RoyalFusionHandler.isBusy(member)) continue;
                EntityBabySymbioteSlug s = (EntityBabySymbioteSlug) member;
                s.setMode(EntityBabySymbioteSlug.MODE_ATTACK);
                s.rushTarget = target;
                s.rushUntil = until;
            }
            member.setAttackTarget(target);
            member.addPotionEffect(new PotionEffect(MobEffects.SPEED, VenomConfig.special.rushTicks, 1, true, false));
            member.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, VenomConfig.special.rushTicks, 0, true, false));
            count++;
        }
        if (count == 0) {
            say(player, "You have no sluglings or thralls to send.");
            return false;
        }
        target.addPotionEffect(new PotionEffect(MobEffects.GLOWING, VenomConfig.special.rushTicks, 0, true, false));
        sound(player, SoundEvents.ENTITY_WOLF_HOWL, 0.6F);
        say(player, "Hive Rush: " + count + (count == 1 ? " follower answers." : " followers answer."));
        return true;
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SLAMS.isEmpty()) return;
        Iterator<Slam> it = SLAMS.iterator();
        while (it.hasNext()) {
            Slam slam = it.next();
            slam.age++;
            if (!slam.target.isEntityAlive() || slam.owner.isDead || slam.target.world != slam.owner.world) {
                it.remove();
                continue;
            }
            if (slam.age == 12) {
                slam.target.motionX = 0.0D;
                slam.target.motionZ = 0.0D;
                slam.target.motionY = -2.4D;
                slam.target.velocityChanged = true;
            }
            if (slam.age > 12 && (slam.target.onGround || slam.age >= 50)) {
                slam.target.hurtResistantTime = 0;
                slam.target.attackEntityFrom(DamageSource.causePlayerDamage(slam.owner),
                        (float) VenomConfig.special.slamDamage);
                shockwave(slam.owner, slam.target);
                it.remove();
            }
        }
    }

    /** Riot's heavy fists, active claws, and camouflage ending when its wearer strikes. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityPlayer) || source.world.isRemote) return;
        EntityPlayer player = (EntityPlayer) source;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE || !cap.isSuitActive()) return;
        EntityLivingBase victim = event.getEntityLiving();
        if (victim == player || ThrallHelper.isHiveMember(victim)) return;

        if (VenomConfig.special.camouflageBreaksOnAttack && active(CAMO_UNTIL, player)) {
            endCamouflage(player);
        }
        if (event.getSource().getImmediateSource() != player) return;   // melee only below

        float amount = event.getAmount();
        if (cap.getType() == SymbioteType.RIOT && cap.getPhase().ordinal() >= 3) {
            amount += (float) VenomConfig.riot.meleeBonus;
        }
        if (active(CLAWS_UNTIL, player)) {
            float bonus = (float) VenomConfig.special.clawsBonusDamage;
            amount += bonus;
            player.heal(bonus * VenomConfig.special.clawsLifestealPercent / 100.0F);
            burst(player, EnumParticleTypes.CRIT, victim.posX, victim.posY + victim.height * 0.5D, victim.posZ, 8, 0.3D);
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.player.getUniqueID();
        SELECTED.remove(id);
        READY.remove(id);
        CLAWS_UNTIL.remove(id);
        CAMO_UNTIL.remove(id);
        Iterator<Slam> it = SLAMS.iterator();
        while (it.hasNext()) {
            if (it.next().owner.getUniqueID().equals(id)) it.remove();
        }
    }
}
