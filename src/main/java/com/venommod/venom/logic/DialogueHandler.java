package com.venommod.venom.logic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModBlocks;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * The symbiote's personality: it comments on what happens around its host.
 * Every line is rate-limited (a global gap plus a per-topic gap) and configurable.
 */
@Mod.EventBusSubscriber
public final class DialogueHandler {
    public enum Trigger { HUNGRY, HOSTILE, LOW_HEALTH, DISCOVERY, PHASE_UP, KILL_STRONG, FIRE, SONIC }

    private static final int ANY = Trigger.values().length;
    private static final Map<UUID, long[]> LAST = new HashMap<UUID, long[]>();

    private DialogueHandler() {}

    /** Short sentence used by the H status report, so the symbiote sounds like it is talking. */
    public static String statusVoice(int level) {
        if (level >= 10) return "We are complete.";
        if (level >= 8) return "We are nearly one.";
        if (level >= 5) return "We are becoming stronger.";
        return "We are growing.";
    }

    /**
     * Speaks a line for the trigger if the cooldowns and chance allow it (or if forced).
     * @return true if a line was actually sent
     */
    public static boolean say(EntityPlayer player, Trigger trigger, boolean force) {
        if (player.world.isRemote || !VenomConfig.dialogue.enabled) return false;
        if (!player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return false;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        SymbioteType type = cap.getType();
        if (type == SymbioteType.NONE) return false;

        long now = player.world.getTotalWorldTime();
        long[] last = LAST.get(player.getUniqueID());
        if (last == null) {
            last = new long[ANY + 1];
            Arrays.fill(last, -1000000L);
            LAST.put(player.getUniqueID(), last);
        }
        if (!force) {
            if (now - last[ANY] < VenomConfig.dialogue.cooldownTicks) return false;
            if (now - last[trigger.ordinal()] < VenomConfig.dialogue.perTriggerCooldownTicks) return false;
            if (player.getRNG().nextInt(100) >= VenomConfig.dialogue.chancePercent) return false;
        }

        String[] lines = lines(type, trigger);
        if (lines == null || lines.length == 0) return false;
        last[ANY] = now;
        last[trigger.ordinal()] = now;
        String line = lines[player.getRNG().nextInt(lines.length)];
        player.sendMessage(new TextComponentString("§5[" + type.getDisplayName() + "] §f" + line));
        return true;
    }

    private static String[] lines(SymbioteType type, Trigger trigger) {
        String[] typed = typed(type, trigger);
        if (typed != null) return typed;
        VenomConfig.Dialogue d = VenomConfig.dialogue;
        switch (trigger) {
            case HUNGRY: return d.hungry;
            case HOSTILE: return d.hostile;
            case LOW_HEALTH: return d.lowHealth;
            case DISCOVERY: return d.discovery;
            case PHASE_UP: return d.phaseUp;
            case KILL_STRONG: return d.killStrong;
            case FIRE: return d.fire;
            case SONIC: return d.sonic;
            default: return null;
        }
    }

    /** Carnage and Anti-Venom speak in their own voices. */
    private static String[] typed(SymbioteType type, Trigger trigger) {
        if (VenomConfig.dialogue.venomVoiceForAll) return null; // every symbiote speaks with Venom's voice
        if (type == SymbioteType.CARNAGE) {
            switch (trigger) {
                case HUNGRY: return new String[] {"HUNGRY! FEED US!", "We want to taste something. Now."};
                case HOSTILE: return new String[] {"Prey. Let us shred it.", "Something comes... good. We want blood."};
                case LOW_HEALTH: return new String[] {"MORE! Do not stop now!", "Pain is only seasoning. FIGHT!"};
                case DISCOVERY: return new String[] {"Something old sleeps here. Let us wake it.", "This place smells of ruin. We like it."};
                case PHASE_UP: return new String[] {"YES! MORE CHAOS!", "WE GROW! LET IT ALL BURN!"};
                case KILL_STRONG: return new String[] {"HA HA! Another one falls!", "Red and wonderful."};
                case FIRE: return new String[] {"Fire?! We do not like this!", "It burns! Make it stop, then make them pay!"};
                case SONIC: return new String[] {"AAAAGH! That noise!", "Stop that SOUND!"};
                default: return null;
            }
        }
        if (type == SymbioteType.ROYAL) {
            switch (trigger) {
                case HUNGRY: return new String[] {"The hive is hungry. Feed your queen.", "A king must eat. Find us prey."};
                case HOSTILE: return new String[] {"Intruders. The hive will answer.", "Something dares approach us. How bold."};
                case LOW_HEALTH: return new String[] {"The hive will not lose its king!", "Rise, my children! Protect us!"};
                case DISCOVERY: return new String[] {"The fallen star... this is where we began.", "Our birthplace. We remember."};
                case PHASE_UP: return new String[] {"The hive grows. The throne draws near.", "More. More power for the crown."};
                case KILL_STRONG: return new String[] {"A worthy tribute to the hive.", "It kneels now. As all shall."};
                case FIRE: return new String[] {"Fire! Our children burn!", "Away from the flames, my king!"};
                case SONIC: return new String[] {"The noise scatters the hive!", "Silence it! Our children cannot hear us!"};
                default: return null;
            }
        }
        if (type == SymbioteType.RIOT) {
            switch (trigger) {
                case HUNGRY: return new String[] {"Feed the engine. We run on meat.", "Eat. A hungry brute is a slow brute."};
                case HOSTILE: return new String[] {"Company. Good. We were getting bored.", "Something wants a fight. We will give it one."};
                case LOW_HEALTH: return new String[] {"Hurts? Good. We do not break.", "Stand up. We are not done."};
                case DISCOVERY: return new String[] {"Rock from the sky. Hit it later.", "This place is cracked open like us."};
                case PHASE_UP: return new String[] {"HARDER. FASTER. WE GROW.", "More weight behind every blow."};
                case KILL_STRONG: return new String[] {"It did not even slow us.", "Another wall knocked down."};
                case FIRE: return new String[] {"Fire cracks our plating! Move!", "Hot! Too hot! Get us out!"};
                case SONIC: return new String[] {"The noise rattles our bones!", "Quiet! Our plates are shaking loose!"};
                default: return null;
            }
        }
        if (type == SymbioteType.ANTI_VENOM) {
            switch (trigger) {
                case HUNGRY: return new String[] {"You should eat. We will wait with you.", "Rest and eat. Strength comes from care."};
                case HOSTILE: return new String[] {"Someone dangerous is near. Stay close to us.", "We sense a threat. We will shield you."};
                case LOW_HEALTH: return new String[] {"Hold on. We are mending you.", "Breathe. We will not let you fall."};
                case DISCOVERY: return new String[] {"There is something strange here. Let us be careful.", "An old wound in the earth. We feel it."};
                case PHASE_UP: return new String[] {"We are growing together. Thank you.", "Stronger, and still gentle. Good."};
                case KILL_STRONG: return new String[] {"It is done. We take no joy in it, but we are safe.", "A hard fight. Well done."};
                case FIRE: return new String[] {"Fire! Step away, quickly!", "The heat hurts us. Please, move."};
                case SONIC: return new String[] {"That sound... it hurts us both.", "Too loud! We cannot hold the suit!"};
                default: return null;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.ticksExisted % 40 != 7) return;
        if (!VenomConfig.dialogue.enabled || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == SymbioteType.NONE || cap.getPhase().ordinal() < 1) return;

        if (player.getHealth() <= player.getMaxHealth() * 0.3F && say(player, Trigger.LOW_HEALTH, false)) return;
        if (player.isBurning() && say(player, Trigger.FIRE, false)) return;
        if (hostileNearby(player) && say(player, Trigger.HOSTILE, false)) return;
        if (player.getFoodStats().getFoodLevel() <= 6 && say(player, Trigger.HUNGRY, false)) return;
        if (player.world.getBlockState(player.getPosition().down()).getBlock() == ModBlocks.METEOR_ROCK) {
            say(player, Trigger.DISCOVERY, false);
        }
    }

    private static boolean hostileNearby(EntityPlayer player) {
        for (EntityMob mob : player.world.getEntitiesWithinAABB(
                EntityMob.class, player.getEntityBoundingBox().grow(12.0D))) {
            if (mob.isEntityAlive() && !ThrallHelper.isThrall(mob)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.player.getUniqueID());
    }
}
