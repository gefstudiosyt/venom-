package com.venommod.venom.config;

import com.venommod.venom.Reference;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Reference.MOD_ID, name = "venom")
public class VenomConfig {
    public static Meteor meteor = new Meteor();
    public static Bond bond = new Bond();
    public static Weakness weakness = new Weakness();
    public static Abilities abilities = new Abilities();
    public static Hive hive = new Hive();
    public static Biomass biomass = new Biomass();
    public static Dialogue dialogue = new Dialogue();
    public static Royal royal = new Royal();
    public static Special special = new Special();
    public static Riot riot = new Riot();
    public static Nest nest = new Nest();
    public static Boss boss = new Boss();

    @Config.Comment("Which skin set the suits and symbiote creatures use. Changes apply after a resource reload (F3+T) or a restart.")
    public static Skins skins = new Skins();

    public static class Skins {
        @Config.Comment("false = the dark vein-pattern skins (default). true = the classic skins where every type has its own surface pattern.")
        public boolean classicSkins = false;
    }

    public static class Meteor {
        @Config.Comment("Enable natural meteor craters in the Overworld.") public boolean enabled = true;
        @Config.RangeInt(min=1,max=100000) public int chunkRarity = 150;
        @Config.RangeInt(min=3,max=16) public int minCraterRadius = 4;
        @Config.RangeInt(min=3,max=16) public int maxCraterRadius = 7;
        @Config.RangeInt(min=0,max=5000) public int minDistanceFromSpawn = 64;
        @Config.Comment("Percent chance a released symbiote is a Carnage variant.")
        @Config.RangeInt(min=0,max=100) public int carnageChance = 5;
        @Config.Comment("Percent chance a released symbiote is a rare Anti-Venom variant.")
        @Config.RangeInt(min=0,max=100) public int antiVenomChance = 2;
        @Config.Comment("Percent chance a released symbiote is one of the rare Azure/Verdant/Volt/Phantom mutations.")
        @Config.RangeInt(min=0,max=100) public int rareMutationChance = 10;
        @Config.Comment("Chance in 1000 that a released symbiote is the very rare Royal Symbiote.")
        @Config.RangeInt(min=0,max=1000) public int royalChancePermille = 5;
        @Config.Comment("Percent chance a released symbiote is the Riot brute (checked after Royal, before the other types).")
        @Config.RangeInt(min=0,max=100) public int riotChance = 3;
        @Config.Comment("Percent chance that a released symbiote is an Ember Venom (fire-proof, hates water).")
        @Config.RangeInt(min=0,max=100) public int emberChance = 3;
        @Config.Comment("Percent chance that a released symbiote is a Quarry Venom (digs fast, sees underground).")
        @Config.RangeInt(min=0,max=100) public int quarryChance = 3;
        @Config.Comment("Percent chance that a released symbiote is an Eclipse Venom (strong at night, weak in sunlight).")
        @Config.RangeInt(min=0,max=100) public int eclipseChance = 3;
        @Config.Comment("Percent chance that a released symbiote is a Toxin (poison aura, immune to poison).")
        @Config.RangeInt(min=0,max=100) public int toxinChance = 2;
        @Config.Comment("Percent chance that a released symbiote is an Agent Venom (speed and jump).")
        @Config.RangeInt(min=0,max=100) public int agentChance = 2;
        @Config.Comment("Percent chance that a released symbiote is a King in Black (very rare; strength, resistance, chilling aura).")
        @Config.RangeInt(min=0,max=100) public int kingChance = 1;
        @Config.Comment("Percent chance that a new meteor's core is a CRACKED core. A cracked core holds no symbiote: it wakes the Ancient Symbiote instead. 0 = never, 100 = every meteor.")
        @Config.RangeInt(min=0,max=100) public int crackedCoreChancePercent = 10;
    }
    public static class Bond {
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase2 = 12000;
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase3 = 36000;
        @Config.Comment("Bond ticks required to reach Phase 4.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase4 = 48000;
        @Config.Comment("Bond ticks required to reach Phase 5.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase5 = 60000;
        @Config.Comment("Bond ticks required to reach Phase 6.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase6 = 72000;
        @Config.Comment("Bond ticks required to reach Phase 7.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase7 = 84000;
        @Config.Comment("Bond ticks required to reach Phase 8.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase8 = 96000;
        @Config.Comment("Bond ticks required to reach Phase 9.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase9 = 108000;
        @Config.Comment("Bond ticks required to reach Phase 10.")
        @Config.RangeInt(min=20,max=1728000) public int ticksForPhase10 = 120000;
        @Config.RangeDouble(min=0,max=4) public double exhaustionPerSecond = 0.15D;
        public boolean whispers = true;
        @Config.RangeInt(min=100,max=72000) public int whisperIntervalTicks = 2400;
        @Config.RangeInt(min=5,max=1200) public int regenIntervalTicks = 40;
    }
    public static class Weakness {
        @Config.RangeDouble(min=1,max=10) public double fireDamageMultiplier = 1.75D;
        public boolean fireRetractsSuit = true;
        @Config.RangeInt(min=20,max=24000) public int retractLockTicks = 200;
        @Config.Comment("Radius in blocks where loud sounds (note blocks, explosions, thunder, Sonic Bell) retract the suit.")
        @Config.RangeInt(min=1,max=64) public int soundRadius = 16;
    }
    public static Mutations mutations = new Mutations();

    public static class Mutations {
        @Config.Comment("Permanent upgrades bought with biomass (key M cycles, Shift+M buys). Order: Bone Armor, Razor Claws, Regeneration, Shadow Movement, Enhanced Tendrils, Hive Master, Devourer, Predator Sense.")
        public boolean enabled = true;
        @Config.RangeInt(min=0,max=5000) public int[] cost = {40, 50, 60, 45, 50, 70, 60, 40};
        @Config.RangeInt(min=1,max=10) public int[] unlockPhase = {4, 4, 5, 5, 6, 7, 6, 5};
        @Config.RangeInt(min=1,max=20) public int boneArmorPoints = 6;
        @Config.RangeDouble(min=0,max=40) public double clawBonusDamage = 3.0D;
        @Config.RangeInt(min=0,max=100) public int regenBelowHealthPercent = 50;
        @Config.RangeInt(min=0,max=100) public int shadowFallReductionPercent = 50;
        @Config.RangeInt(min=0,max=300) public int tendrilBonusPercent = 50;
        @Config.RangeInt(min=0,max=64) public int hiveSlots = 4;
        @Config.RangeDouble(min=0,max=40) public double devourHeal = 4.0D;
        @Config.RangeInt(min=0,max=50) public int devourBiomass = 4;
        @Config.RangeInt(min=4,max=64) public int senseRadius = 18;
    }

    public static class Abilities {
        @Config.RangeDouble(min=1,max=16) public double tendrilRange = 5.0D;
        @Config.RangeDouble(min=0.5,max=100) public double tendrilDamage = 6.0D;
        @Config.RangeDouble(min=0.5,max=100) public double spikeDamage = 5.0D;
        @Config.RangeInt(min=1,max=64) public int spikeCount = 12;
        @Config.RangeDouble(min=0.5,max=40) public double biteHeal = 4.0D;
        @Config.RangeInt(min=0,max=2400) public int cooldownTicks = 40;
        @Config.RangeDouble(min=4,max=96) public double grappleRange = 32.0D;
    }
    public static class Hive {
        @Config.Comment("Compatibility: controlled creatures (vanilla and modded bosses included) never hurt their owner or the owner's hive, even with explosions, projectiles and area effects.")
        public boolean bossCompat = true;
        @Config.RangeInt(min=4,max=128) public int radius = 32;
        @Config.RangeInt(min=20,max=1200) public int glowTicks = 100;
        @Config.RangeInt(min=20,max=1200) public int alertIntervalTicks = 100;
        @Config.RangeInt(min=0,max=1728000) public int thrallDurationTicks = 6000;
        @Config.RangeInt(min=0,max=72000) public int mindControlCooldownTicks = 600;
        @Config.Comment("Starting follower slots at Phase 10; one extra slot is earned each interval.")
        @Config.RangeInt(min=20,max=1728000) public int ticksPerExtraFollower = 12000;
        @Config.Comment("Maximum combined number of summoned slugs and converted creatures.")
        @Config.RangeInt(min=3,max=32) public int maxFollowers = 8;
        @Config.Comment("Progress ticks a takeover needs while all required sluglings hold on (20 ticks = 1 second).")
        @Config.RangeInt(min=20,max=2400) public int takeoverTicks = 100;
        @Config.Comment("A takeover fails if it is not finished within this many ticks.")
        @Config.RangeInt(min=40,max=6000) public int takeoverMaxTicks = 400;
        @Config.Comment("Creatures up to this much max health need 1 slugling.")
        @Config.RangeInt(min=1,max=1000) public int smallHealth = 12;
        @Config.Comment("Creatures up to this much max health need 2 sluglings.")
        @Config.RangeInt(min=1,max=1000) public int mediumHealth = 30;
        @Config.Comment("Creatures up to this much max health need 3 sluglings; stronger ones cannot be taken.")
        @Config.RangeInt(min=1,max=1000) public int largeHealth = 80;
        @Config.Comment("Scales a creature's max health before the size check. 100 = normal, 200 = twice as hard.")
        @Config.RangeInt(min=10,max=1000) public int takeoverDifficultyPercent = 100;
        @Config.Comment("Allow bosses and very strong creatures to be taken over (always needs 3 sluglings).")
        public boolean allowBosses = false;
        @Config.Comment("How far from you (blocks) a creature can be to target it with N.")
        @Config.RangeDouble(min=2,max=32) public double takeoverRange = 10.0D;
        @Config.Comment("How far from the target (blocks) your sluglings can be to answer the call.")
        @Config.RangeDouble(min=2,max=64) public double slugRange = 16.0D;
    }
    public static class Biomass {
        @Config.Comment("Turn the biomass system off to make every biomass cost free and stop gaining it.")
        public boolean enabled = true;
        @Config.RangeInt(min=10,max=5000) public int maxBiomass = 200;
        @Config.Comment("Biomass a new bond starts with.")
        @Config.RangeInt(min=0,max=5000) public int startingBiomass = 20;
        @Config.Comment("Biomass gained = victim max health divided by this value.")
        @Config.RangeDouble(min=0.5,max=100) public double healthPerBiomass = 4.0D;
        @Config.Comment("Victims with at least this much max health count as strong.")
        @Config.RangeInt(min=2,max=1000) public int strongHealth = 40;
        @Config.RangeDouble(min=1,max=10) public double strongMultiplier = 2.0D;
        @Config.Comment("Percent of the normal biomass gained when the hive (sluglings, controlled creatures) makes the kill.")
        @Config.RangeInt(min=0,max=100) public int hiveKillPercent = 50;
        @Config.Comment("The symbiote automatically spends biomass to heal you (below half health) and your sluglings.")
        public boolean autoUse = true;
        @Config.RangeInt(min=0,max=1000) public int healCost = 5;
        @Config.RangeDouble(min=0.5,max=40) public double healAmount = 4.0D;
        @Config.RangeInt(min=0,max=1000) public int slugHealCost = 3;
        @Config.Comment("Biomass spent to birth one slugling (J).")
        @Config.RangeInt(min=0,max=1000) public int slugCost = 10;
        @Config.Comment("Biomass spent to instantly mend a suit that was forced to retract.")
        @Config.RangeInt(min=0,max=1000) public int repairCost = 15;
    }
    public static class Dialogue {
        public boolean enabled = true;
        @Config.Comment("Every symbiote type speaks with Venom's voice lines. Turn off to give Carnage, Anti-Venom, Royal and Riot their own voices.")
        public boolean venomVoiceForAll = true;
        @Config.Comment("Minimum ticks between any two spoken lines (20 ticks = 1 second).")
        @Config.RangeInt(min=0,max=72000) public int cooldownTicks = 900;
        @Config.Comment("Minimum ticks before the same kind of line can repeat.")
        @Config.RangeInt(min=0,max=72000) public int perTriggerCooldownTicks = 3600;
        @Config.Comment("Percent chance a line is spoken when its trigger happens (0 = never, except phase-ups).")
        @Config.RangeInt(min=0,max=100) public int chancePercent = 100;
        @Config.Comment("Lines used by Venom and the rare mutations. Carnage and Anti-Venom have their own built-in voices.")
        public String[] hungry = {"We are hungry.", "Feed us. Feed us soon.", "Your stomach growls. So do we."};
        public String[] hostile = {"Something is hunting us.", "Danger near. We are ready.", "We can smell it. It is close."};
        public String[] lowHealth = {"WE MUST SURVIVE!", "We are hurt! Do not die, we need you!", "Fight! Fight or we both fall!"};
        public String[] discovery = {"Interesting... there is something here.", "This place calls to us.", "We remember this... the fallen star."};
        public String[] phaseUp = {"YES! WE ARE BECOMING STRONGER!", "We grow. We evolve. We are more.", "Can you feel it? WE ARE CHANGING!"};
        public String[] killStrong = {"WE ARE PLEASED.", "A fine kill. We savor it.", "Strong prey. Good. Very good."};
        public String[] fire = {"Fire... WE HATE FIRE!", "It burns! Away from the flames!", "Put it out! PUT IT OUT!"};
        public String[] sonic = {"That sound! It tears at us!", "Make it stop! The noise!", "We cannot hold together..."};
    }
    public static class Royal {
        @Config.Comment("Slugling stats for levels 1-4 (Normal, Fused, Greater, Royal).")
        public double[] health = {8.0D, 20.0D, 48.0D, 120.0D};
        public double[] damage = {2.5D, 4.5D, 7.0D, 12.0D};
        public double[] armor = {0.0D, 2.0D, 8.0D, 14.0D};
        public double[] speed = {0.30D, 0.30D, 0.28D, 0.26D};
        @Config.Comment("Hive slots used by a level 1-4 slug. Fusing never changes the total unless you change these.")
        public int[] slotCost = {1, 2, 4, 8};
        @Config.Comment("Biomass needed to fuse into level 2, 3 and 4.")
        public int[] fusionBiomass = {5, 15, 40};
        @Config.Comment("Length of the fusion animation in ticks. 0 skips the animation.")
        @Config.RangeInt(min=0,max=400) public int fusionTicks = 60;
        @Config.RangeInt(min=0,max=6000) public int fusionCooldownTicks = 100;
        @Config.Comment("Royal Symbiote hive: slots at Phase 10, then one more per interval, up to the maximum.")
        @Config.RangeInt(min=3,max=128) public int startSlots = 8;
        @Config.RangeInt(min=20,max=1728000) public int ticksPerExtraSlot = 6000;
        @Config.RangeInt(min=3,max=256) public int maxSlots = 32;
        @Config.Comment("How far (blocks) a Royal Slug's commands reach other sluglings.")
        @Config.RangeInt(min=8,max=128) public int commandRange = 48;
        @Config.Comment("A level 4 Royal Slug can take over bosses (the takeover then needs a level 4 slug).")
        public boolean bossTakeover = true;
        @Config.RangeInt(min=20,max=24000) public int devourCooldownTicks = 400;
        @Config.RangeInt(min=10,max=200) public int devourTicks = 40;
        @Config.RangeDouble(min=1,max=1000) public double devourDamage = 30.0D;
        @Config.Comment("Percent of the Royal Devour damage that bosses take.")
        @Config.RangeInt(min=0,max=100) public int devourBossPercent = 25;
        @Config.Comment("Percent of its max health the Royal Slug heals when it devours.")
        @Config.RangeInt(min=0,max=100) public int devourHealPercent = 25;
        @Config.RangeInt(min=0,max=1000) public int devourBiomass = 10;
        @Config.RangeDouble(min=2,max=32) public double devourRange = 8.0D;
    }
    public static class Special {
        @Config.Comment("Turn the selectable special abilities (keys Z = choose, X = use) on or off.")
        public boolean enabled = true;
        @Config.Comment("Order: Tendril Grab, Tendril Slam, Symbiote Shield, Symbiote Claws, Predator Sense, Camouflage, Devour, Hive Rush. Bond phase needed for each.")
        public int[] unlockPhase = {4, 4, 3, 3, 3, 4, 6, 10};
        @Config.Comment("Cooldown in ticks for each ability (same order, 20 ticks = 1 second).")
        public int[] cooldownTicks = {100, 160, 400, 300, 600, 600, 300, 1200};
        @Config.Comment("Biomass each ability costs (same order). 0 = free.")
        public int[] biomassCost = {0, 5, 10, 8, 5, 10, 0, 20};
        @Config.RangeDouble(min=2,max=48) public double grabRange = 14.0D;
        @Config.RangeDouble(min=0.2,max=4) public double grabPull = 1.5D;
        @Config.RangeDouble(min=0,max=100) public double grabDamage = 3.0D;
        @Config.RangeDouble(min=2,max=32) public double slamRange = 10.0D;
        @Config.RangeDouble(min=0,max=200) public double slamDamage = 14.0D;
        @Config.Comment("Percent of the slam damage that bosses take (bosses are not lifted).")
        @Config.RangeInt(min=0,max=100) public int slamBossPercent = 50;
        @Config.RangeDouble(min=0,max=16) public double slamShockRadius = 3.5D;
        @Config.RangeDouble(min=0,max=100) public double slamShockDamage = 5.0D;
        @Config.RangeInt(min=20,max=2400) public int shieldTicks = 300;
        @Config.Comment("Absorption level of the shield. Level 0 gives 4 extra health (2 hearts); each level adds 4 more, so 2 = 12.")
        @Config.RangeInt(min=0,max=9) public int shieldAbsorptionLevel = 2;
        @Config.RangeInt(min=20,max=2400) public int clawsTicks = 300;
        @Config.RangeDouble(min=0,max=100) public double clawsBonusDamage = 4.0D;
        @Config.Comment("Percent of the claw bonus damage you heal back.")
        @Config.RangeInt(min=0,max=100) public int clawsLifestealPercent = 50;
        @Config.RangeDouble(min=4,max=96) public double senseRange = 32.0D;
        @Config.RangeInt(min=20,max=2400) public int senseTicks = 200;
        @Config.RangeInt(min=20,max=2400) public int camouflageTicks = 400;
        @Config.Comment("Attacking while camouflaged breaks the invisibility.")
        public boolean camouflageBreaksOnAttack = true;
        @Config.RangeDouble(min=1,max=8) public double devourRange = 4.0D;
        @Config.Comment("A creature at or below this percent of its max health can be devoured outright.")
        @Config.RangeInt(min=1,max=100) public int devourThresholdPercent = 35;
        @Config.Comment("Damage dealt when the target is too healthy (or a boss) to be devoured outright.")
        @Config.RangeDouble(min=0,max=100) public double devourWeakDamage = 8.0D;
        @Config.RangeDouble(min=0,max=40) public double devourHeal = 8.0D;
        @Config.RangeInt(min=0,max=1000) public int devourBiomass = 8;
        @Config.RangeDouble(min=8,max=128) public double rushRange = 48.0D;
        @Config.RangeInt(min=20,max=2400) public int rushTicks = 200;
    }
    public static HiveCore hiveCore = new HiveCore();

    public static class HiveCore {
        @Config.Comment("The player-owned Hive Core block: biomass bank, slug pen, slug healing, defence and a fusion chamber.")
        public boolean enabled = true;
        @Config.RangeInt(min=1,max=3) public int maxLevel = 3;
        @Config.RangeInt(min=2,max=32) public int baseRadius = 8;
        @Config.RangeInt(min=0,max=16) public int radiusPerLevel = 4;
        @Config.Comment("Biomass from the bank spent to grow the core from level 1, 2 and 3 (also needs a diamond).")
        @Config.RangeInt(min=0,max=5000) public int[] upgradeBiomass = {60, 150, 300};
        @Config.RangeInt(min=10,max=100000) public int bankMax = 2000;
        @Config.RangeInt(min=1,max=64) public int slugSlotsBase = 3;
        @Config.RangeInt(min=0,max=32) public int slugSlotsPerLevel = 2;
        @Config.Comment("Biomass paid per second to heal one slug near the core. -1 turns healing off.")
        @Config.RangeInt(min=-1,max=100) public int healCost = 1;
        @Config.RangeInt(min=1,max=20) public int healPerLevel = 2;
        @Config.RangeDouble(min=0,max=20) public double defenseDamage = 1.0D;
        @Config.RangeInt(min=20,max=600) public int fusionTicks = 80;
    }

    public static Hunger hunger = new Hunger();
    public static Traits traits = new Traits();
    public static Corrupted corrupted = new Corrupted();

    public static class Hunger {
        @Config.Comment("The symbiote grows hungry while the suit is on (Phase 3+). Kills and bites feed it; starvation weakens and then gnaws at the host.")
        public boolean enabled = true;
        @Config.Comment("Hunger (0-100) gained per minute with the suit on.")
        @Config.RangeDouble(min=0,max=100) public double gainPerMinute = 6.0D;
        @Config.Comment("Percent of the normal relief a kill gives.")
        @Config.RangeInt(min=0,max=500) public int killReliefPercent = 100;
        @Config.RangeInt(min=0,max=100) public int biteRelief = 10;
        @Config.Comment("Damage every 5 seconds once hunger is 100 (never takes the host below 3 hearts). 0 = no gnawing.")
        @Config.RangeDouble(min=0,max=20) public double gnawDamage = 1.0D;
    }

    public static class Traits {
        @Config.Comment("Devoured Traits: killing a spider, blaze, creeper, enderman, slime, zombie or skeleton while suited grants its trait for a while.")
        public boolean enabled = true;
        @Config.RangeInt(min=1,max=10) public int minPhase = 6;
        @Config.RangeInt(min=200,max=72000) public int durationTicks = 3600;
    }

    public static class Corrupted {
        @Config.Comment("A feral Corrupted Symbiote occasionally hunts strong hosts at night in the Overworld.")
        public boolean enabled = true;
        @Config.RangeInt(min=1,max=10) public int minPhase = 5;
        @Config.Comment("Percent chance per check (every checkIntervalTicks) that one appears.")
        @Config.RangeInt(min=0,max=100) public int chancePercent = 10;
        @Config.RangeInt(min=100,max=72000) public int checkIntervalTicks = 1200;
        @Config.RangeDouble(min=5,max=1000) public double health = 90.0D;
        @Config.RangeDouble(min=1,max=100) public double damage = 8.0D;
        @Config.RangeInt(min=0,max=200) public int biomassSteal = 8;
    }

    public static class Nest {
        @Config.Comment("Generate symbiote nests under meteor craters.")
        public boolean enabled = true;
        @Config.Comment("Percent chance that a meteor crater has a nest beneath it.")
        @Config.RangeInt(min=0,max=100) public int chancePercent = 30;
        @Config.Comment("Radius of the nest chamber in blocks.")
        @Config.RangeInt(min=3,max=8) public int radius = 5;
        @Config.Comment("How far below the crater the nest chamber is centred.")
        @Config.RangeInt(min=4,max=40) public int depth = 9;
        @Config.Comment("Place a spawner that keeps producing small hostile symbiote spawn.")
        public boolean spawner = true;
        @Config.RangeInt(min=0,max=6) public int chests = 2;
        @Config.Comment("Wild symbiote slugs placed around each new crater.")
        @Config.RangeInt(min=0,max=8) public int craterSlugs = 2;
        @Config.Comment("Biomass one Biomass Clump gives when used.")
        @Config.RangeInt(min=1,max=1000) public int clumpBiomass = 15;
    }
    public static class Boss {
        @Config.Comment("Each phase has its own attacks (acid spit, snare, slam, barrage, crown storm). Turn off to keep only the lash, summons and spines.")
        public boolean phaseAttacks = true;
        @Config.Comment("Percent of damage the phase attacks deal on top of the boss damage scaling.")
        @Config.RangeInt(min=0,max=1000) public int phaseAttackPercent = 100;
        @Config.RangeDouble(min=0,max=100) public double spitDamage = 4.0D;
        @Config.RangeDouble(min=0,max=100) public double snareDamage = 3.0D;
        @Config.RangeDouble(min=0,max=100) public double slamDamage = 8.0D;
        @Config.RangeDouble(min=0,max=100) public double barrageDamage = 6.0D;
        @Config.RangeDouble(min=0,max=100) public double stormDamage = 10.0D;
        @Config.Comment("Boss evolution: biomass the boss needs in total to reach phases 1 to 5 (the first entry should stay 0).")
        public int[] phaseBiomass = {0, 80, 220, 450, 800};
        @Config.Comment("Percent of the base health the boss has in phases 1 to 5.")
        public int[] phaseHealthPercent = {100, 125, 160, 210, 280};
        @Config.Comment("Percent of its base melee, lash and spine damage in phases 1 to 5.")
        public int[] phaseDamagePercent = {100, 115, 135, 160, 200};
        @Config.Comment("Biomass the boss gathers by itself per minute while its chunks are loaded.")
        @Config.RangeInt(min=0,max=1000) public int passiveBiomassPerMinute = 6;
        @Config.Comment("Percent of a dead creature's max health the boss absorbs when it dies within 32 blocks of it (players count triple).")
        @Config.RangeInt(min=0,max=1000) public int feedPercent = 50;
        @Config.Comment("Biomass gained each time the boss hits a player.")
        @Config.RangeInt(min=0,max=1000) public int feedPerPlayerHit = 6;
        @Config.Comment("In phase 5 the boss reveals where it is. 0 = never, 1 = players within 256 blocks, 2 = every player on the server.")
        @Config.RangeInt(min=0,max=2) public int coordinatesMode = 2;
        @Config.Comment("Ticks between coordinate announcements while it is in phase 5.")
        @Config.RangeInt(min=200,max=240000) public int coordinateIntervalTicks = 12000;
        @Config.Comment("A cracked core wakes the boss when a survival player comes this close (0 = only when the core is broken).")
        @Config.RangeInt(min=0,max=64) public int awakenRange = 10;
        @Config.Comment("No new boss wakes while this many are alive in loaded chunks.")
        @Config.RangeInt(min=1,max=16) public int maxAlive = 2;
        @Config.RangeDouble(min=20,max=5000) public double health = 300.0D;
        @Config.Comment("Scales the boss's health and every attack it makes. 100 = normal, 150 = harder, 50 = easier.")
        @Config.RangeInt(min=25,max=400) public int difficultyPercent = 100;
        @Config.RangeDouble(min=1,max=100) public double meleeDamage = 8.0D;
        @Config.Comment("Ticks between tendril lashes (stage 1; later stages are faster).")
        @Config.RangeInt(min=40,max=1200) public int lashIntervalTicks = 140;
        @Config.RangeDouble(min=3,max=24) public double lashRange = 9.0D;
        @Config.RangeDouble(min=1,max=100) public double lashDamage = 7.0D;
        @Config.Comment("Ticks between summons of small symbiote spawn (stages 2 and 3).")
        @Config.RangeInt(min=60,max=2400) public int summonIntervalTicks = 400;
        @Config.RangeInt(min=1,max=16) public int maxSummons = 6;
        @Config.Comment("Damage of the stage-3 spine shot. Hiding behind a block avoids it.")
        @Config.RangeDouble(min=1,max=100) public double spineDamage = 6.0D;
        @Config.Comment("Once per fight, below half health, the boss channels a regeneration.")
        public boolean regenerates = true;
        @Config.RangeInt(min=20,max=600) public int regenTicks = 120;
        @Config.Comment("Percent of its max health it heals if the regeneration is not interrupted.")
        @Config.RangeInt(min=1,max=100) public int regenPercent = 12;
        @Config.Comment("Taking this percent of its max health in damage while regenerating breaks it and staggers the boss.")
        @Config.RangeInt(min=1,max=50) public int regenBreakPercent = 6;
        @Config.Comment("No single hit can take more than this percent of the boss's max health.")
        @Config.RangeInt(min=1,max=100) public int maxHitPercent = 15;
        @Config.RangeDouble(min=1,max=10) public double fireMultiplier = 1.5D;
        @Config.Comment("Bond ticks the Heart of the Ancient adds when used (24000 = one day).")
        @Config.RangeInt(min=0,max=1728000) public int rewardBondTicks = 24000;
        @Config.RangeInt(min=0,max=1000) public int rewardBiomass = 100;
    }
    public static class Riot {
        @Config.Comment("Riot hosts (suit on, Phase 3+) get Resistance and Strength levels. 0 = Resistance I, -1 = none.")
        @Config.RangeInt(min=-1,max=3) public int resistanceLevel = 0;
        @Config.Comment("Strength level from Phase 6. -1 = none.")
        @Config.RangeInt(min=-1,max=3) public int strengthLevel = 0;
        @Config.Comment("Percent of knockback a Riot host ignores while suited (0-100).")
        @Config.RangeInt(min=0,max=100) public int knockbackResistPercent = 100;
        @Config.Comment("Extra melee damage a suited Riot host deals (Phase 3+).")
        @Config.RangeDouble(min=0,max=50) public double meleeBonus = 2.0D;
    }
    @Mod.EventBusSubscriber(modid = Reference.MOD_ID)
    public static class Sync {
        @SubscribeEvent public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (Reference.MOD_ID.equals(event.getModID())) ConfigManager.sync(Reference.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
