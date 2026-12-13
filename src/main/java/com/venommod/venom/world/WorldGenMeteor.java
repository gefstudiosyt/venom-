package com.venommod.venom.world;
import java.util.Random;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntitySymbioteSlug;
import com.venommod.venom.init.ModBlocks;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
public class WorldGenMeteor implements IWorldGenerator {
    @Override public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!VenomConfig.meteor.enabled || world.provider.getDimension() != 0) return;
        if (random.nextInt(Math.max(1, VenomConfig.meteor.chunkRarity)) != 0) return;
        // +8 keeps the crater inside the area Minecraft has already generated around this chunk.
        int x=chunkX*16+8+random.nextInt(16), z=chunkZ*16+8+random.nextInt(16);
        BlockPos spawn=world.getSpawnPoint(); double min=VenomConfig.meteor.minDistanceFromSpawn;
        if ((x-spawn.getX())*(double)(x-spawn.getX()) + (z-spawn.getZ())*(double)(z-spawn.getZ()) < min*min) return;
        BlockPos surface=world.getHeight(new BlockPos(x,0,z));
        int low=Math.min(VenomConfig.meteor.minCraterRadius,VenomConfig.meteor.maxCraterRadius);
        int high=Math.max(VenomConfig.meteor.minCraterRadius,VenomConfig.meteor.maxCraterRadius);
        int radius=low+random.nextInt(high-low+1);
        MeteorCrater.generate(world,surface,radius);

        // Rare ore buried in the crater floor.
        for (int i=0;i<4;i++) {
            int ox=x+random.nextInt(radius*2+1)-radius, oz=z+random.nextInt(radius*2+1)-radius;
            BlockPos floor=world.getHeight(new BlockPos(ox,0,oz)).down();
            if (world.getBlockState(floor).getBlock()==ModBlocks.METEOR_ROCK) {
                world.setBlockState(floor, random.nextInt(6)==0 ? Blocks.DIAMOND_ORE.getDefaultState() : Blocks.GOLD_ORE.getDefaultState(), 2);
            }
        }

        // Wild slugs wait around the crater.
        for (int i=0;i<VenomConfig.nest.craterSlugs;i++) {
            int sx=x+random.nextInt(7)-3, sz=z+random.nextInt(7)-3;
            BlockPos top=world.getHeight(new BlockPos(sx,0,sz));
            EntitySymbioteSlug slug=new EntitySymbioteSlug(world);
            slug.setLocationAndAngles(sx+0.5D, top.getY(), sz+0.5D, random.nextFloat()*360F, 0F);
            slug.enablePersistence();
            world.spawnEntity(slug);
        }

        if (VenomConfig.nest.enabled && random.nextInt(100) < VenomConfig.nest.chancePercent) {
            WorldGenNest.generate(world, new BlockPos(x, surface.getY() - Math.max(2, radius/2), z), random);
        }
    }
}
