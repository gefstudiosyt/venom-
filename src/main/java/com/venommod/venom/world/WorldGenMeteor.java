package com.venommod.venom.world;
import java.util.Random;
import com.venommod.venom.config.VenomConfig;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
public class WorldGenMeteor implements IWorldGenerator {
    @Override public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!VenomConfig.meteor.enabled || world.provider.getDimension() != 0) return;
        if (random.nextInt(Math.max(1, VenomConfig.meteor.chunkRarity)) != 0) return;
        int x=chunkX*16+random.nextInt(16), z=chunkZ*16+random.nextInt(16);
        BlockPos spawn=world.getSpawnPoint(); double min=VenomConfig.meteor.minDistanceFromSpawn;
        if ((x-spawn.getX())*(double)(x-spawn.getX()) + (z-spawn.getZ())*(double)(z-spawn.getZ()) < min*min) return;
        BlockPos surface=world.getHeight(new BlockPos(x,0,z));
        int low=Math.min(VenomConfig.meteor.minCraterRadius,VenomConfig.meteor.maxCraterRadius);
        int high=Math.max(VenomConfig.meteor.minCraterRadius,VenomConfig.meteor.maxCraterRadius);
        MeteorCrater.generate(world,surface,low+random.nextInt(high-low+1));
    }
}
