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
    @Mod.EventBusSubscriber(modid = Reference.MOD_ID)
    public static class Sync {
        @SubscribeEvent public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (Reference.MOD_ID.equals(event.getModID())) ConfigManager.sync(Reference.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
