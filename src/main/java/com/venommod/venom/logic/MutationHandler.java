package com.venommod.venom.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.Mutation;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Biomass-bought mutations: selection, purchase and every gameplay effect. All effects need the suit on. */
@Mod.EventBusSubscriber
public final class MutationHandler {
    private static final UUID ARMOR_ID = UUID.fromString("6f0f2c0e-2b7e-4d54-9a31-3b6a0a1e7d11");
    private static final Map<UUID, Integer> SELECTED = new HashMap<UUID, Integer>();

    private MutationHandler() {}

    private static ISymbiote cap(EntityPlayer player) {
        return player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                ? player.getCapability(CapabilityHandler.SYMBIOTE, null) : null;
    }

    private static boolean active(EntityPlayer player, Mutation m) {
        ISymbiote cap = cap(player);
        return VenomConfig.mutations.enabled && cap != null && cap.isSuitActive()
                && cap.getType() != SymbioteType.NONE && Mutation.has(cap, m);
    }

    private static int at(int[] array, int index, int fallback) {
        return index >= 0 && index < array.length ? array[index] : fallback;
    }

    public static double tendrilMultiplier(EntityPlayer player) {
        return active(player, Mutation.ENHANCED_TENDRILS) ? 1.0D + VenomConfig.mutations.tendrilBonusPercent / 100.0D : 1.0D;
    }

    // ------------------------------------------------------------------ key M

    /** M cycles through the mutations, Shift+M buys the selected one. */
    public static void press(EntityPlayer player) {
        if (player.world.isRemote) return;
        ISymbiote cap = cap(player);
        if (cap == null || cap.getType() == SymbioteType.NONE) return;
        if (!VenomConfig.mutations.enabled) {
            say(player, "Mutations are disabled.");
            return;
        }
        Mutation[] all = Mutation.values();
        Integer stored = SELECTED.get(player.getUniqueID());
        if (player.isSneaking()) {
            if (stored == null) {
                say(player, "Press M first to choose a mutation.");
                return;
            }
            buy(player, cap, all[stored]);
            return;
        }
        int current = stored == null ? 0 : (stored + 1) % all.length;
        SELECTED.put(player.getUniqueID(), current);
        Mutation m = all[current];
        int cost = at(VenomConfig.mutations.cost, m.ordinal(), 50);
        int phase = at(VenomConfig.mutations.unlockPhase, m.ordinal(), 5);
        String state = Mutation.has(cap, m) ? "\u00a7aowned"
                : cap.getPhase().ordinal() < phase ? "\u00a7cneeds Phase " + phase
                : "\u00a7e" + cost + " biomass (you have " + cap.getBiomass() + ")";
        say(player, "\u00a75" + m.getDisplayName() + " \u00a77- " + m.getDescription() + " " + state
                + (Mutation.has(cap, m) ? "" : " \u00a78[Shift+M to buy]"));
    }

    private static void buy(EntityPlayer player, ISymbiote cap, Mutation m) {
        if (Mutation.has(cap, m)) {
            say(player, "We already carry " + m.getDisplayName() + ".");
            return;
        }
        int phase = at(VenomConfig.mutations.unlockPhase, m.ordinal(), 5);
        if (cap.getPhase().ordinal() < phase) {
            say(player, m.getDisplayName() + " needs a Phase " + phase + " bond.");
            return;
        }
        int cost = at(VenomConfig.mutations.cost, m.ordinal(), 50);
        if (!VenomConfig.biomass.enabled) cost = 0;
        if (!BiomassHandler.spend(player, cost)) {
            say(player, "Not enough biomass for " + m.getDisplayName() + " (" + cost + " needed, " + cap.getBiomass() + " held).");
            return;
        }
        cap.setMutations(cap.getMutations() | m.bit());
        CapabilityHandler.sync(player);
        say(player, "\u00a75We grow: " + m.getDisplayName() + "!");
        DialogueHandler.say(player, DialogueHandler.Trigger.PHASE_UP, true);
    }

    private static void say(EntityPlayer player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    // ------------------------------------------------------------------ effects

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote) return;
        int t = player.ticksExisted;

        if (t % 20 == 7) updateArmor(player);
        if (t % 20 == 9 && active(player, Mutation.REGENERATION)
                && player.getHealth() < player.getMaxHealth() * VenomConfig.mutations.regenBelowHealthPercent / 100.0F) {
            player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 50, 1, true, false));
        }
        if (t % 10 == 5 && player.isSneaking() && active(player, Mutation.SHADOW_MOVEMENT)) {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 30, 1, true, false));
        }
        if (t % 40 == 11 && active(player, Mutation.PREDATOR_SENSE)) {
            double r = VenomConfig.mutations.senseRadius;
            for (EntityLivingBase e : player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                    player.getEntityBoundingBox().grow(r))) {
                if (e instanceof IMob && e.isEntityAlive() && !ThrallHelper.isHiveMember(e)) {
                    e.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 60, 0, true, false));
                }
            }
        }
    }

    private static void updateArmor(EntityPlayer player) {
        IAttributeInstance armor = player.getEntityAttribute(SharedMonsterAttributes.ARMOR);
        if (armor == null) return;
        AttributeModifier existing = armor.getModifier(ARMOR_ID);
        boolean want = active(player, Mutation.BONE_ARMOR);
        if (want && existing == null) {
            armor.applyModifier(new AttributeModifier(ARMOR_ID, "venom.bone_armor", VenomConfig.mutations.boneArmorPoints, 0));
        } else if (!want && existing != null) {
            armor.removeModifier(ARMOR_ID);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        Entity attacker = source.getTrueSource();
        if (attacker instanceof EntityPlayer && source.getImmediateSource() == attacker
                && active((EntityPlayer) attacker, Mutation.RAZOR_CLAWS)) {
            event.setAmount(event.getAmount() + (float) VenomConfig.mutations.clawBonusDamage);
        }
        if (event.getEntityLiving() instanceof EntityPlayer && source == DamageSource.FALL
                && active((EntityPlayer) event.getEntityLiving(), Mutation.SHADOW_MOVEMENT)) {
            event.setAmount(event.getAmount() * (1.0F - VenomConfig.mutations.shadowFallReductionPercent / 100.0F));
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        Entity attacker = event.getSource().getTrueSource();
        if (event.getEntityLiving().world.isRemote || !(attacker instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) attacker;
        if (event.getEntityLiving() == player || !active(player, Mutation.DEVOURER)) return;
        player.heal((float) VenomConfig.mutations.devourHeal);
        BiomassHandler.add(player, VenomConfig.mutations.devourBiomass);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SELECTED.remove(event.player.getUniqueID());
    }
}
