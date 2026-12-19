package com.venommod.venom.entity;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.logic.BiomassHandler;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * The Ancient Symbiote, a nest boss with three stages:
 *   1. Melee and a telegraphed tendril lash that pulls everyone toward it.
 *   2. Below 66% health it calls small symbiote spawn, and (once, below 50%) channels a
 *      regeneration that heavy damage can break.
 *   3. Below 33% it is faster, lashes more often and fires spine shots that cover can block.
 * Every strong attack has a wind-up with particles and a sound, and no single hit can take
 * more than a configured share of its health, so the fight stays fair.
 */
public class EntityAncientSymbiote extends EntityMob {
    private final BossInfoServer bossInfo = new BossInfoServer(
            new TextComponentString("The Ancient Symbiote"), BossInfo.Color.PURPLE, BossInfo.Overlay.NOTCHED_10);

    private int stage = 1;
    private int lashCooldown = 80;
    private int lashWindup;
    private int summonCooldown = 200;
    // phase attacks (see phaseAttacks)
    private int atkA = 60;
    private int atkB = 100;
    private int atkC = 200;
    private int slamWindup;
    private int stormWindup;
    private double[][] stormPoints = new double[0][];
    private int volleyCooldown = 100;
    private int volleyWindup;
    private EntityLivingBase volleyTarget;
    private int regenTicks;
    private float regenDamage;
    private boolean regenUsed;
    private int stagger;

    /** Evolution phase 1 to 5, synced so the client can scale the model. */
    private static final DataParameter<Integer> PHASE =
            EntityDataManager.<Integer>createKey(EntityAncientSymbiote.class, DataSerializers.VARINT);
    private int biomass;
    private int passiveTimer;
    private int coordinateTimer;

    public EntityAncientSymbiote(World world) {
        super(world);
        experienceValue = 250;
        enablePersistence();
        updateSize();
        refreshBar();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(PHASE, Integer.valueOf(1));
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (PHASE.equals(key)) updateSize();
    }

    public int getPhase() {
        return Math.max(1, Math.min(5, dataManager.get(PHASE).intValue()));
    }

    private static final String[] PHASE_NAMES = {
            "The Blob", "The Awakening", "Hive Lord", "Ancient One", "True Ancient"};
    private static final float[] PHASE_SCALE = {2.0F, 1.1F, 1.3F, 1.5F, 1.7F};
    private static final float[] PHASE_WIDTH = {1.8F, 0.9F, 1.2F, 1.6F, 2.2F};
    private static final float[] PHASE_HEIGHT = {1.3F, 1.9F, 2.6F, 3.7F, 5.0F};

    private static int idx(int phase) {
        return Math.max(1, Math.min(5, phase)) - 1;
    }

    /** Name of a phase: Blob, Awakening, Hive Lord, Ancient One, True Ancient. */
    public static String phaseName(int phase) {
        return PHASE_NAMES[idx(phase)];
    }

    /** Render scale of the phase's model (the models are built at different sizes). */
    public static float modelScale(int phase) {
        return PHASE_SCALE[idx(phase)];
    }

    private void updateSize() {
        int i = idx(getPhase());
        setSize(PHASE_WIDTH[i], PHASE_HEIGHT[i]);
    }

    @Override
    public String getName() {
        return phaseName(getPhase());
    }

    /** The boss bar only appears once the boss reaches phase 4; the title follows the phase. */
    private void refreshBar() {
        bossInfo.setName(phaseTitle());
        bossInfo.setVisible(getPhase() >= 4);
        bossInfo.setColor(getPhase() >= 5 ? BossInfo.Color.RED : BossInfo.Color.PURPLE);
    }

    private static double scale() {
        return VenomConfig.boss.difficultyPercent / 100.0D;
    }

    private static int percentAt(int[] values, int phase, int fallback) {
        return values != null && phase - 1 >= 0 && phase - 1 < values.length ? Math.max(1, values[phase - 1]) : fallback;
    }

    private double damageScale() {
        return scale() * percentAt(VenomConfig.boss.phaseDamagePercent, getPhase(), 100) / 100.0D;
    }

    private double lashRange() {
        return VenomConfig.boss.lashRange + 0.5D * (getPhase() - 1);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackMelee(this, 1.0D, true));
        tasks.addTask(5, new EntityAIWander(this, 0.7D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 16.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>(this, EntityPlayer.class, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        int phase = getPhase();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(
                VenomConfig.boss.health * scale() * percentAt(VenomConfig.boss.phaseHealthPercent, phase, 100) / 100.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.26D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(
                VenomConfig.boss.meleeDamage * scale() * percentAt(VenomConfig.boss.phaseDamagePercent, phase, 100) / 100.0D);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(6.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.9D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
    }

    @Override
    public boolean isNonBoss() {
        return false;
    }

    @Override
    public boolean canDespawn() {
        return false;
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        bossInfo.addPlayer(player);
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        bossInfo.removePlayer(player);
    }

    // ------------------------------------------------------------------ damage rules

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage()) amount *= (float) VenomConfig.boss.fireMultiplier;
        float cap = getMaxHealth() * VenomConfig.boss.maxHitPercent / 100.0F;
        if (!source.canHarmInCreative() && amount > cap) amount = cap;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !world.isRemote && regenTicks > 0) {
            regenDamage += amount;
            if (regenDamage >= getMaxHealth() * VenomConfig.boss.regenBreakPercent / 100.0F) interruptRegen();
        }
        return hurt;
    }

    // ------------------------------------------------------------------ behaviour

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        bossInfo.setPercent(getHealth() / getMaxHealth());

        int wanted = getHealth() > getMaxHealth() * 0.66F ? 1 : getHealth() > getMaxHealth() * 0.33F ? 2 : 3;
        if (wanted > stage) enterStage(wanted);

        // Evolution: slow passive feeding, and the phase-5 coordinate broadcast.
        if (++passiveTimer >= 1200) {
            passiveTimer = 0;
            feed(VenomConfig.boss.passiveBiomassPerMinute);
        }
        if (getPhase() >= 5) {
            if (ticksExisted % 40 == 0) addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 0, true, false));
            if (--coordinateTimer <= 0) {
                coordinateTimer = VenomConfig.boss.coordinateIntervalTicks;
                announceLocation();
            }
        }

        if (stagger > 0) {
            stagger--;
            getNavigator().clearPath();
            return;
        }
        if (regenTicks > 0) {
            tickRegen();
            return;
        }
        if (VenomConfig.boss.regenerates && !regenUsed && stage >= 2 && getHealth() < getMaxHealth() * 0.5F) {
            startRegen();
            return;
        }

        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive()) return;

        // Tendril lash: wind-up first so players have time to move away.
        if (lashWindup > 0) {
            lashWindup--;
            telegraphRing(1.0D - lashWindup / 24.0D);
            if (lashWindup == 0) lash();
        } else if (--lashCooldown <= 0 && getDistanceSq(target) <= square(lashRange() + 3.0D)) {
            lashWindup = 24;
            lashCooldown = Math.max(40, VenomConfig.boss.lashIntervalTicks - (stage - 1) * 35);
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL,
                    SoundCategory.HOSTILE, 1.5F, 0.6F);
        }

        if (VenomConfig.boss.phaseAttacks) phaseAttacks(target);

        if (stage >= 2 && --summonCooldown <= 0) {
            summonCooldown = VenomConfig.boss.summonIntervalTicks;
            summon(2);
        }

        if (stage >= 3) {
            if (volleyWindup > 0) {
                volleyWindup--;
                if (volleyWindup == 0) fireSpine();
            } else if (--volleyCooldown <= 0 && getDistanceSq(target) <= square(22.0D) && canEntityBeSeen(target)) {
                volleyCooldown = 90;
                volleyWindup = 18;
                volleyTarget = target;
                world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_WITHER_SHOOT,
                        SoundCategory.HOSTILE, 1.2F, 0.5F);
            }
        }
    }

    private static double square(double value) {
        return value * value;
    }

    // ------------------------------------------------------------------ phase attacks

    private float pdmg(double base) {
        return (float) (base * damageScale() * VenomConfig.boss.phaseAttackPercent / 100.0D);
    }

    /**
     * Every phase has its own moves on top of the stage behaviour:
     * 1 Blob: acid spit and ooze pounce. 2 Awakening: tendril snare. 3 Hive Lord: armour slam.
     * 4 Ancient One: tendril barrage and crest pulse. 5 True Ancient: barrage on more targets and the crown storm.
     */
    private void phaseAttacks(EntityLivingBase target) {
        int phase = getPhase();
        double dist2 = getDistanceSq(target);
        atkA--;
        atkB--;
        atkC--;

        if (phase == 1) {
            if (atkA <= 0 && dist2 > 9.0D && dist2 < square(13.0D) && canEntityBeSeen(target)) {
                atkA = 70;
                spit(target);
            }
            if (atkB <= 0 && dist2 > 9.0D && dist2 < square(9.0D) && onGround) {
                atkB = 110;
                pounce(target);
            }
        } else if (phase == 2) {
            if (atkA <= 0 && dist2 > 4.0D && dist2 < square(13.0D) && canEntityBeSeen(target)) {
                atkA = 130;
                snare(target);
            }
        } else if (phase == 3) {
            if (slamWindup > 0) {
                slamWindup--;
                telegraphRing(1.0D - slamWindup / 20.0D);
                if (slamWindup == 0) slam();
            } else if (atkA <= 0 && dist2 < square(8.0D)) {
                atkA = 150;
                slamWindup = 20;
                world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_IRONGOLEM_ATTACK,
                        SoundCategory.HOSTILE, 1.6F, 0.5F);
            }
        } else {
            if (atkA <= 0 && dist2 < square(16.0D)) {
                atkA = phase >= 5 ? 110 : 150;
                barrage(phase >= 5 ? 5 : 3);
            }
            if (phase == 4 && atkB <= 0 && dist2 < square(10.0D)) {
                atkB = 280;
                pulse();
            }
            if (phase >= 5) {
                if (stormWindup > 0) {
                    stormWindup--;
                    stormTelegraph();
                    if (stormWindup == 0) stormStrike();
                } else if (atkC <= 0 && dist2 < square(24.0D)) {
                    atkC = 230;
                    stormStart();
                }
            }
        }
    }

    /** Phase 1: a glob of acid that poisons. */
    private void spit(EntityLivingBase target) {
        if (!isVictim(target)) return;
        target.attackEntityFrom(DamageSource.causeMobDamage(this), pdmg(VenomConfig.boss.spitDamage));
        target.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0));
        line(target);
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_SLIME_ATTACK, SoundCategory.HOSTILE, 1.2F, 0.5F);
    }

    /** Phase 1: the blob leaps at its target. */
    private void pounce(EntityLivingBase target) {
        double dx = target.posX - posX;
        double dz = target.posZ - posZ;
        double length = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
        motionX = dx / length * 0.9D;
        motionZ = dz / length * 0.9D;
        motionY = 0.55D;
        velocityChanged = true;
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_SLIME_JUMP, SoundCategory.HOSTILE, 1.4F, 0.4F);
    }

    /** Phase 2: a tendril catches the target and drags it in. */
    private void snare(EntityLivingBase target) {
        if (!isVictim(target)) return;
        target.attackEntityFrom(DamageSource.causeMobDamage(this), pdmg(VenomConfig.boss.snareDamage));
        double dx = posX - target.posX;
        double dz = posZ - target.posZ;
        double length = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
        target.motionX = dx / length * 1.1D;
        target.motionY = 0.25D;
        target.motionZ = dz / length * 1.1D;
        target.velocityChanged = true;
        target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 2));
        line(target);
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_FLAP, SoundCategory.HOSTILE, 1.0F, 1.2F);
    }

    /** Phase 3: the armoured fist hits the ground, hurling everyone nearby into the air. */
    private void slam() {
        double radius = 6.5D;
        float damage = pdmg(VenomConfig.boss.slamDamage);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class,
                getEntityBoundingBox().grow(radius))) {
            if (!isVictim(entity) || getDistanceSq(entity) > radius * radius) continue;
            entity.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
            entity.motionY = 0.8D;
            entity.velocityChanged = true;
        }
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, posX, posY + 0.2D, posZ,
                    6, radius * 0.4D, 0.1D, radius * 0.4D, 0.0D);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 1.5F, 0.6F);
    }

    /** Phases 4-5: tendrils lash out at several victims at once. */
    private void barrage(int maxTargets) {
        int hit = 0;
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class,
                getEntityBoundingBox().grow(16.0D))) {
            if (hit >= maxTargets) break;
            if (!isVictim(entity) || !canEntityBeSeen(entity)) continue;
            entity.attackEntityFrom(DamageSource.causeMobDamage(this), pdmg(VenomConfig.boss.barrageDamage));
            entity.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
            line(entity);
            hit++;
        }
        if (hit > 0) {
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.HOSTILE, 1.3F, 0.7F);
        }
    }

    /** Phase 4: the crest flares, blinding everyone close by. */
    private void pulse() {
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(10.0D))) {
            if (!isVictim(player)) continue;
            player.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0));
            player.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 80, 0));
        }
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, posX, posY + height, posZ,
                    60, 1.2D, 0.8D, 1.2D, 0.2D);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1.5F, 0.6F);
    }

    /** Phase 5: the crown marks the ground under every player; moments later tendrils erupt there. */
    private void stormStart() {
        java.util.List<EntityPlayer> players = world.getEntitiesWithinAABB(EntityPlayer.class,
                getEntityBoundingBox().grow(24.0D));
        java.util.List<double[]> points = new java.util.ArrayList<double[]>();
        for (EntityPlayer player : players) {
            if (!isVictim(player)) continue;
            points.add(new double[]{player.posX, player.posY, player.posZ});
            for (int i = 0; i < 2; i++) {
                points.add(new double[]{player.posX + (rand.nextDouble() - 0.5D) * 8.0D, player.posY,
                        player.posZ + (rand.nextDouble() - 0.5D) * 8.0D});
            }
        }
        if (points.isEmpty()) return;
        stormPoints = points.toArray(new double[points.size()][]);
        stormWindup = 34;
        tell("\u00a7cThe True Ancient calls down its tendrils!");
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 2.0F, 0.4F);
    }

    private void stormTelegraph() {
        if (!(world instanceof WorldServer) || stormWindup % 3 != 0) return;
        WorldServer ws = (WorldServer) world;
        double radius = 2.2D * (1.0D - stormWindup / 34.0D) + 0.4D;
        for (double[] point : stormPoints) {
            for (int i = 0; i < 8; i++) {
                double angle = i * (Math.PI / 4.0D);
                ws.spawnParticle(EnumParticleTypes.REDSTONE, point[0] + Math.cos(angle) * radius, point[1] + 0.1D,
                        point[2] + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void stormStrike() {
        float damage = pdmg(VenomConfig.boss.stormDamage);
        for (double[] point : stormPoints) {
            net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(
                    point[0] - 2.2D, point[1] - 1.0D, point[2] - 2.2D, point[0] + 2.2D, point[1] + 3.0D, point[2] + 2.2D);
            for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (!isVictim(entity)) continue;
                entity.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
                entity.motionY = 0.6D;
                entity.velocityChanged = true;
            }
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, point[0], point[1] + 1.0D, point[2],
                        25, 0.4D, 1.0D, 0.4D, 0.05D);
            }
        }
        stormPoints = new double[0][];
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.HOSTILE, 1.5F, 1.3F);
    }

    private void enterStage(int newStage) {
        stage = newStage;
        if (newStage == 2) {
            tell("§5The Ancient Symbiote shrieks. The nest answers!");
            summon(3);
        } else if (newStage >= 3) {
            tell("§5The Ancient Symbiote is enraged!");
            getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.31D);
            summon(2);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL,
                SoundCategory.HOSTILE, 2.0F, 0.5F);
    }

    private void tell(String message) {
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(40.0D))) {
            player.sendStatusMessage(new TextComponentString(message), true);
        }
    }

    private boolean isVictim(EntityLivingBase entity) {
        if (entity == this || !entity.isEntityAlive()) return false;
        if (entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            return !player.isCreative() && !player.isSpectator();
        }
        return ThrallHelper.isHiveMember(entity);
    }

    private void telegraphRing(double progress) {
        if (!(world instanceof WorldServer) || ticksExisted % 2 != 0) return;
        WorldServer ws = (WorldServer) world;
        double radius = Math.max(1.0D, lashRange() * progress);
        for (int i = 0; i < 16; i++) {
            double angle = i * (Math.PI * 2.0D / 16.0D);
            ws.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, posX + Math.cos(angle) * radius, posY + 0.3D,
                    posZ + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void lash() {
        double range = lashRange();
        float damage = (float) (VenomConfig.boss.lashDamage * damageScale());
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class,
                getEntityBoundingBox().grow(range))) {
            if (!isVictim(entity) || getDistanceSq(entity) > range * range) continue;
            entity.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
            double dx = posX - entity.posX;
            double dz = posZ - entity.posZ;
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length > 0.01D) {
                entity.motionX = dx / length * 0.9D;
                entity.motionY = 0.35D;
                entity.motionZ = dz / length * 0.9D;
                entity.velocityChanged = true;
            }
            entity.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
            line(entity);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                SoundCategory.HOSTILE, 1.5F, 0.5F);
    }

    private void line(EntityLivingBase target) {
        if (!(world instanceof WorldServer)) return;
        WorldServer ws = (WorldServer) world;
        double fx = posX, fy = posY + height * 0.6D, fz = posZ;
        double tx = target.posX - fx, ty = target.posY + target.height * 0.5D - fy, tz = target.posZ - fz;
        double length = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (length < 0.01D) return;
        for (double d = 0.0D; d < length; d += 0.6D) {
            double t = d / length;
            ws.spawnParticle(EnumParticleTypes.SMOKE_LARGE, fx + tx * t, fy + ty * t, fz + tz * t,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void fireSpine() {
        EntityLivingBase target = volleyTarget;
        volleyTarget = null;
        if (target == null || !target.isEntityAlive() || getDistanceSq(target) > square(24.0D)
                || !canEntityBeSeen(target) || !isVictim(target)) {
            return;   // the target moved out of range or took cover
        }
        target.attackEntityFrom(DamageSource.causeMobDamage(this), (float) (VenomConfig.boss.spineDamage * damageScale()));
        line(target);
        world.playSound(null, target.posX, target.posY, target.posZ, SoundEvents.ENTITY_ARROW_HIT,
                SoundCategory.HOSTILE, 1.0F, 0.6F);
    }

    private void summon(int count) {
        int alive = world.getEntitiesWithinAABB(EntitySymbioteSpawn.class, getEntityBoundingBox().grow(32.0D)).size();
        int limit = VenomConfig.boss.maxSummons + (getPhase() - 1);
        count += (getPhase() - 1) / 2;
        for (int i = 0; i < count && alive < limit; i++, alive++) {
            EntitySymbioteSpawn spawn = new EntitySymbioteSpawn(world);
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            spawn.setLocationAndAngles(posX + Math.cos(angle) * 2.5D, posY, posZ + Math.sin(angle) * 2.5D,
                    rand.nextFloat() * 360.0F, 0.0F);
            if (!world.getCollisionBoxes(spawn, spawn.getEntityBoundingBox()).isEmpty()) continue;
            if (getAttackTarget() != null) spawn.setAttackTarget(getAttackTarget());
            world.spawnEntity(spawn);
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, spawn.posX, spawn.posY + 0.2D,
                        spawn.posZ, 8, 0.2D, 0.1D, 0.2D, 0.02D);
            }
        }
    }

    // ------------------------------------------------------------------ regeneration

    private void startRegen() {
        regenUsed = true;
        regenTicks = VenomConfig.boss.regenTicks;
        regenDamage = 0.0F;
        getNavigator().clearPath();
        tell("§5The Ancient Symbiote knits itself together! Hit it hard to break it!");
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL,
                SoundCategory.HOSTILE, 1.5F, 1.4F);
    }

    private void tickRegen() {
        getNavigator().clearPath();
        motionX = 0.0D;
        motionZ = 0.0D;
        regenTicks--;
        heal(getMaxHealth() * VenomConfig.boss.regenPercent / 100.0F / Math.max(1, VenomConfig.boss.regenTicks));
        addPotionEffect(new PotionEffect(MobEffects.GLOWING, 10, 0, true, false));
        if (world instanceof WorldServer && ticksExisted % 3 == 0) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.HEART, posX, posY + height * 0.8D, posZ,
                    2, 0.6D, 0.6D, 0.6D, 0.0D);
        }
    }

    private void interruptRegen() {
        regenTicks = 0;
        stagger = 60;
        addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 2));
        tell("§5Its regeneration is broken!");
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.HOSTILE, 1.0F, 0.8F);
    }

    // ------------------------------------------------------------------ evolution

    /** Called when something dies near the boss, when it hits a player, and by its passive growth. */
    public void feed(int amount) {
        if (amount <= 0 || world.isRemote || !isEntityAlive()) return;
        biomass += amount;
        int[] needs = VenomConfig.boss.phaseBiomass;
        while (getPhase() < 5 && needs != null && getPhase() < needs.length && biomass >= needs[getPhase()]) {
            evolve();
        }
    }

    private void evolve() {
        int next = getPhase() + 1;
        float ratio = getHealth() / getMaxHealth();
        dataManager.set(PHASE, Integer.valueOf(next));
        applyPhaseStats();
        setHealth(Math.min(getMaxHealth(), getMaxHealth() * Math.min(1.0F, ratio + 0.25F)));
        refreshBar();
        tell("§5The Ancient Symbiote evolves into " + phaseName(next) + ". Phase " + next + " of 5.");
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL,
                SoundCategory.HOSTILE, 2.5F, 0.4F + 0.1F * next);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, posX, posY + height * 0.5D, posZ,
                    60, width * 0.6D, height * 0.4D, width * 0.6D, 0.05D);
        }
        if (next >= 5) {
            coordinateTimer = 0;   // announce right away on the next tick
        }
    }

    private void applyPhaseStats() {
        int phase = getPhase();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(
                VenomConfig.boss.health * scale() * percentAt(VenomConfig.boss.phaseHealthPercent, phase, 100) / 100.0D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(
                VenomConfig.boss.meleeDamage * scale() * percentAt(VenomConfig.boss.phaseDamagePercent, phase, 100) / 100.0D);
    }

    private ITextComponent phaseTitle() {
        return new TextComponentString(phaseName(getPhase()) + " - Phase " + getPhase());
    }

    private void announceLocation() {
        int mode = VenomConfig.boss.coordinatesMode;
        if (mode <= 0) return;
        ITextComponent message = new TextComponentString("§4§lThe Ancient Symbiote has reached its final form. §r§cIt is at X "
                + (int) posX + "  Y " + (int) posY + "  Z " + (int) posZ + ".");
        if (mode == 2) {
            MinecraftServer server = world.getMinecraftServer();
            if (server != null) server.getPlayerList().sendMessage(message);
        } else {
            for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(256.0D))) {
                player.sendMessage(message);
            }
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (hit && target instanceof EntityPlayer) feed(VenomConfig.boss.feedPerPlayerHit);
        return hit;
    }

    // ------------------------------------------------------------------ waking up

    private static int aliveCount(World world) {
        int alive = 0;
        for (Entity entity : world.loadedEntityList) {
            if (entity instanceof EntityAncientSymbiote && entity.isEntityAlive()) alive++;
        }
        return alive;
    }

    public static boolean canAwaken(World world) {
        return aliveCount(world) < VenomConfig.boss.maxAlive;
    }

    /** Hatches a phase-1 boss from a cracked core at pos. Returns false if the limit of bosses is reached. */
    public static boolean awaken(World world, BlockPos pos) {
        if (world.isRemote || !canAwaken(world)) return false;
        EntityAncientSymbiote boss = new EntityAncientSymbiote(world);
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (int dy = 0; dy <= 16; dy++) {          // climb out of the crater floor until there is room
            boss.setLocationAndAngles(x, pos.getY() + dy, z, world.rand.nextFloat() * 360.0F, 0.0F);
            if (world.getCollisionBoxes(boss, boss.getEntityBoundingBox()).isEmpty()) break;
        }
        world.spawnEntity(boss);
        world.playSound(null, pos, SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3.0F, 0.5F);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, x, pos.getY() + 1.0D, z, 3, 1.0D, 0.5D, 1.0D, 0.0D);
        }
        boss.tell("§5The cracked core splits. The Ancient Symbiote wakes.");
        return true;
    }

    // ------------------------------------------------------------------ death and saving

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (world.isRemote) return;
        entityDropItem(new ItemStack(ModItems.ANCIENT_HEART), 0.6F);
        entityDropItem(new ItemStack(ModItems.BIOMASS_CLUMP, 6 + rand.nextInt(7) + getPhase() * 2), 0.6F);
        entityDropItem(new ItemStack(Items.DIAMOND, 2 + rand.nextInt(4)), 0.6F);
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(40.0D))) {
            BiomassHandler.add(player, VenomConfig.boss.rewardBiomass);
            player.sendMessage(new TextComponentString("§5The Ancient Symbiote collapses. Its heart lies in the remains."));
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("VenomRegenUsed", regenUsed);
        tag.setInteger("VenomBossPhase", getPhase());
        tag.setInteger("VenomBossBiomass", biomass);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        regenUsed = tag.getBoolean("VenomRegenUsed");
        biomass = tag.getInteger("VenomBossBiomass");
        if (tag.hasKey("VenomBossPhase")) {
            // /summon venom:ancient_symbiote ~ ~ ~ {VenomBossPhase:5} starts it at that phase.
            int phase = Math.max(1, Math.min(5, tag.getInteger("VenomBossPhase")));
            if (phase != getPhase()) {
                dataManager.set(PHASE, Integer.valueOf(phase));
                float ratio = getHealth() / getMaxHealth();
                applyPhaseStats();
                setHealth(getMaxHealth() * Math.max(0.01F, Math.min(1.0F, ratio)));
            }
            int[] needs = VenomConfig.boss.phaseBiomass;
            if (needs != null && phase - 1 < needs.length) biomass = Math.max(biomass, needs[phase - 1]);
        }
        stage = getHealth() > getMaxHealth() * 0.66F ? 1 : getHealth() > getMaxHealth() * 0.33F ? 2 : 3;
        refreshBar();
    }
}
