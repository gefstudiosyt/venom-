package com.venommod.venom.logic;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityCorruptedSymbiote;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A feral Corrupted Symbiote occasionally hunts strong hosts at night. At most one per player, and only in the Overworld. */
@Mod.EventBusSubscriber
public final class CorruptedSpawner {
    private CorruptedSpawner() {}

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        VenomConfig.Corrupted cfg = VenomConfig.corrupted;
        if (player.world.isRemote || !cfg.enabled || player.ticksExisted % Math.max(100, cfg.checkIntervalTicks) != 41) return;
        if (player.isCreative() || player.isSpectator() || player.world.provider.getDimension() != 0
                || player.world.isDaytime() || !player.hasCapability(CapabilityHandler.SYMBIOTE, null)) return;
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        if (cap.getType() == SymbioteType.NONE || cap.getPhase().ordinal() < cfg.minPhase) return;
        if (player.world.rand.nextInt(100) >= cfg.chancePercent) return;
        if (!player.world.getEntitiesWithinAABB(EntityCorruptedSymbiote.class,
                player.getEntityBoundingBox().grow(64.0D)).isEmpty()) return;

        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = player.world.rand.nextDouble() * Math.PI * 2.0D;
            int x = (int) (player.posX + Math.cos(angle) * 22.0D);
            int z = (int) (player.posZ + Math.sin(angle) * 22.0D);
            if (!player.world.isBlockLoaded(new BlockPos(x, 64, z))) continue;
            BlockPos ground = player.world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
            if (player.world.getBlockState(ground.down()).getMaterial().isLiquid()) continue;
            EntityCorruptedSymbiote corrupted = new EntityCorruptedSymbiote(player.world);
            corrupted.setLocationAndAngles(x + 0.5D, ground.getY(), z + 0.5D, player.world.rand.nextFloat() * 360.0F, 0.0F);
            if (!player.world.getCollisionBoxes(corrupted, corrupted.getEntityBoundingBox()).isEmpty()) continue;
            corrupted.setAttackTarget(player);
            if (player.world.spawnEntity(corrupted)) {
                player.sendStatusMessage(new TextComponentString("\u00a74Something wearing a stolen suit is hunting us."), true);
            }
            return;
        }
    }
}
