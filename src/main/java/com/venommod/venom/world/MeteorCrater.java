package com.venommod.venom.world;
import com.venommod.venom.init.ModBlocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
public final class MeteorCrater {
    private MeteorCrater() {}
    public static void generate(World world, BlockPos center, int radius) {
        int depth = Math.max(2, radius / 2);
        for (int dx=-radius; dx<=radius; dx++) for (int dz=-radius; dz<=radius; dz++) {
            double distance = Math.sqrt(dx*dx + dz*dz); if (distance > radius) continue;
            int floorY = center.getY() - (int)Math.round((radius-distance)*0.35D);
            for (int y=center.getY(); y>=floorY-depth; y--) {
                BlockPos pos = new BlockPos(center.getX()+dx, y, center.getZ()+dz);
                if (y > floorY) world.setBlockToAir(pos);
                else if (y == floorY) world.setBlockState(pos, ModBlocks.METEOR_ROCK.getDefaultState(), 2);
            }
        }
        // A cracked core sits in plain sight on the crater floor; a normal core stays buried below it.
        if (world.rand.nextInt(100) < com.venommod.venom.config.VenomConfig.meteor.crackedCoreChancePercent) {
            int floorY = center.getY() - (int)Math.round(radius*0.35D);
            world.setBlockState(new BlockPos(center.getX(), floorY, center.getZ()), ModBlocks.CRACKED_CORE.getDefaultState(), 2);
        } else {
            world.setBlockState(new BlockPos(center.getX(), center.getY()-depth, center.getZ()), ModBlocks.SYMBIOTE_CORE.getDefaultState(), 2);
        }
    }
}
