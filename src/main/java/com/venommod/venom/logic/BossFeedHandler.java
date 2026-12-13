package com.venommod.venom.logic;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityAncientSymbiote;
import com.venommod.venom.entity.EntitySymbioteSpawn;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The Ancient Symbiote absorbs biomass from creatures that die near it, so it evolves as a fight drags on. */
@Mod.EventBusSubscriber
public final class BossFeedHandler {
    private static final double RANGE = 32.0D;

    private BossFeedHandler() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote || victim instanceof EntityAncientSymbiote || victim instanceof EntitySymbioteSpawn) return;
        if (VenomConfig.boss.feedPercent <= 0) return;

        EntityAncientSymbiote nearest = null;
        double best = RANGE * RANGE;
        for (EntityAncientSymbiote boss : victim.world.getEntitiesWithinAABB(EntityAncientSymbiote.class,
                victim.getEntityBoundingBox().grow(RANGE))) {
            double d = boss.getDistanceSq(victim);
            if (boss.isEntityAlive() && d <= best) {
                best = d;
                nearest = boss;
            }
        }
        if (nearest == null) return;

        double amount = victim.getMaxHealth() * VenomConfig.boss.feedPercent / 100.0D;
        if (victim instanceof EntityPlayer) amount *= 3.0D;
        nearest.feed((int) Math.max(1.0D, Math.round(amount)));
    }
}
