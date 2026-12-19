package com.venommod.venom.logic;

import java.util.UUID;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Passive perks and quirks of the rare symbiote types (Phase 2+, checked once per second). */
@Mod.EventBusSubscriber
public final class SymbiotePerks {
    private static final UUID RIOT_KNOCKBACK = UUID.fromString("5f0c3e0a-7d11-4b6e-9a62-0e4d51c7a9b3");

    private SymbiotePerks() {}

    /** A suited Riot host (Phase 3+) shrugs off knockback; the modifier is removed again otherwise. */
    private static void updateRiotKnockback(EntityPlayer player, ISymbiote cap) {
        IAttributeInstance attribute = player.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE);
        if (attribute == null) return;
        boolean want = cap.getType() == SymbioteType.RIOT && cap.isSuitActive()
                && cap.getPhase().ordinal() >= 3 && VenomConfig.riot.knockbackResistPercent > 0;
        AttributeModifier existing = attribute.getModifier(RIOT_KNOCKBACK);
        if (want && existing == null) {
            attribute.applyModifier(new AttributeModifier(RIOT_KNOCKBACK, "venom_riot_knockback",
                    VenomConfig.riot.knockbackResistPercent / 100.0D, 0));
        } else if (!want && existing != null) {
            attribute.removeModifier(RIOT_KNOCKBACK);
        }
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player.ticksExisted % 20 != 0
                || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        updateRiotKnockback(player, cap);
        if (cap.getPhase().ordinal() < 2) return;

        SymbioteType type = cap.getType();
        boolean suit = cap.isSuitActive();
        if (type == SymbioteType.RIOT && suit && cap.getPhase().ordinal() >= 3) {
            if (VenomConfig.riot.resistanceLevel >= 0) {
                player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60,
                        VenomConfig.riot.resistanceLevel, true, false));
            }
            if (VenomConfig.riot.strengthLevel >= 0 && cap.getPhase().ordinal() >= 6) {
                player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60,
                        VenomConfig.riot.strengthLevel, true, false));
            }
        } else if (!suit) {
            return; // type perks only work while the suit is on
        } else if (type == SymbioteType.AZURE) {
            player.addPotionEffect(new PotionEffect(MobEffects.WATER_BREATHING, 60, 0, true, false));
        } else if (type == SymbioteType.VERDANT) {
            BlockPos pos = new BlockPos(player.posX, player.posY + 1.0D, player.posZ);
            if (player.world.isDaytime() && player.world.canSeeSky(pos)) {
                player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 60, 0, true, false));
            }
        } else if (type == SymbioteType.VOLT) {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
            player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 60, 0, true, false));
            if (player.isInWater()) {
                WeaknessHandler.forceRetract(player, "Water shorts out the symbiote!");
            }
        } else if (type == SymbioteType.TOXIN) {
            player.removePotionEffect(MobEffects.POISON);
            player.removePotionEffect(MobEffects.WITHER);
            if (player.ticksExisted % 20 == 0) {
                for (net.minecraft.entity.monster.EntityMob mob : player.world.getEntitiesWithinAABB(
                        net.minecraft.entity.monster.EntityMob.class, player.getEntityBoundingBox().grow(4.0D))) {
                    if (mob.isEntityAlive() && !ThrallHelper.isHiveMember(mob)) {
                        mob.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                    }
                }
            }
        } else if (type == SymbioteType.AGENT_VENOM) {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
            player.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 60, 0, true, false));
        } else if (type == SymbioteType.KING_IN_BLACK) {
            player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, 0, true, false));
            player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 0, true, false));
            if (player.ticksExisted % 20 == 0) {
                for (net.minecraft.entity.monster.EntityMob mob : player.world.getEntitiesWithinAABB(
                        net.minecraft.entity.monster.EntityMob.class, player.getEntityBoundingBox().grow(6.0D))) {
                    if (mob.isEntityAlive() && !ThrallHelper.isHiveMember(mob)) {
                        mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
                    }
                }
            }
        } else if (type == SymbioteType.EMBER) {
            player.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            if (player.isInWater()) {
                player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, true, false));
            }
        } else if (type == SymbioteType.QUARRY) {
            BlockPos at = new BlockPos(player.posX, player.posY + 1.0D, player.posZ);
            if (player.posY < 56.0D && !player.world.canSeeSky(at)) {
                player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 60, 1, true, false));
                player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 260, 0, true, false));
            }
        } else if (type == SymbioteType.ECLIPSE) {
            BlockPos at = new BlockPos(player.posX, player.posY + 1.0D, player.posZ);
            if (player.world.provider.getDimension() == 0) {
                if (!player.world.isDaytime()) {
                    player.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, 0, true, false));
                    player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
                } else if (player.world.canSeeSky(at)) {
                    player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, true, false));
                }
            }
        } else if (type == SymbioteType.PHANTOM) {
            if (suit && player.isSneaking() && cap.getPhase().ordinal() >= 3) {
                player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 40, 0, true, false));
            }
        }
    }
}
