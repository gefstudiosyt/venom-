package com.venommod.venom.logic;

import com.venommod.venom.Reference;
import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import net.minecraft.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class HiveFollowerEvents {
    private HiveFollowerEvents() {}

    @SubscribeEvent
    public static void onFollowerDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof EntityBabySymbioteSlug || ThrallHelper.owner(entity) != null) {
            MindControlHandler.releaseFollowerCount(entity);
            if (!(entity instanceof EntityBabySymbioteSlug)) {
                ThrallHelper.clear(entity);
            }
        }
    }
}
