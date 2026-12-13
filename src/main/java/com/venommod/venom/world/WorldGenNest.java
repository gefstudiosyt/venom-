package com.venommod.venom.world;

import java.util.Random;

import com.venommod.venom.Reference;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.init.ModBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A symbiote nest: an oval chamber below a meteor crater, lined with organic blocks, reached by a
 * three-block-wide shaft from the crater. It holds loot chests and a spawner of small hostile spawn.
 */
public final class WorldGenNest {
    private WorldGenNest() {}

    public static boolean generate(World world, BlockPos crater, Random random) {
        VenomConfig.Nest cfg = VenomConfig.nest;
        int rx = cfg.radius;
        int ry = Math.max(3, (int) Math.ceil(cfg.radius * 0.7D));
        int cy = Math.max(rx + 10, crater.getY() - cfg.depth);
        int cx = crater.getX();
        int cz = crater.getZ();
        if (cy + ry >= crater.getY() - 1) return false;                  // no room under this crater

        if (touchesLiquid(world, cx, cy, cz, rx + 2, ry + 2)) return false;

        // Shaft from the crater floor down into the chamber.
        for (int y = crater.getY() - 1; y >= cy; y--) {      // starts below the buried core, which stays intact
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    if (!world.isAirBlock(pos) && world.getBlockState(pos).getBlock() != Blocks.BEDROCK) {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        // Carve the chamber and line its shell.
        for (int dx = -rx - 1; dx <= rx + 1; dx++) {
            for (int dy = -ry - 1; dy <= ry + 1; dy++) {
                for (int dz = -rx - 1; dz <= rx + 1; dz++) {
                    double d = (dx * dx) / (double) (rx * rx) + (dy * dy) / (double) (ry * ry) + (dz * dz) / (double) (rx * rx);
                    BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                    IBlockState state = world.getBlockState(pos);
                    if (state.getBlock() == Blocks.BEDROCK) continue;
                    if (d <= 1.0D) {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    } else if (d <= 1.4D && state.getMaterial().isSolid()) {
                        world.setBlockState(pos, shellBlock(random, state), 2);
                    }
                }
            }
        }

        int floorY = cy - ry + 1;                                        // first air layer inside the chamber

        // Cobwebs hang from the ceiling; a few glowstone clusters light the dark.
        for (int i = 0; i < rx * 6; i++) {
            int dx = random.nextInt(rx * 2 + 1) - rx;
            int dz = random.nextInt(rx * 2 + 1) - rx;
            BlockPos ceiling = new BlockPos(cx + dx, cy + ry - 1, cz + dz);
            if (world.isAirBlock(ceiling) && !world.isAirBlock(ceiling.up())) {
                world.setBlockState(ceiling, random.nextInt(5) == 0 ? Blocks.GLOWSTONE.getDefaultState() : Blocks.WEB.getDefaultState(), 2);
            }
        }

        // Loot.
        int placed = 0;
        for (int tries = 0; tries < 40 && placed < cfg.chests; tries++) {
            int dx = random.nextInt(rx * 2 - 3) - (rx - 2);
            int dz = random.nextInt(rx * 2 - 3) - (rx - 2);
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;        // keep the shaft clear
            BlockPos spot = findFloor(world, cx + dx, cz + dz, cy - ry - 1, cy + ry);
            if (spot == null) continue;
            world.setBlockState(spot, Blocks.CHEST.getDefaultState(), 2);
            TileEntity tile = world.getTileEntity(spot);
            if (tile instanceof TileEntityChest) {
                ((TileEntityChest) tile).setLootTable(new ResourceLocation(Reference.MOD_ID, "chests/nest"), random.nextLong());
            }
            placed++;
        }

        // The spawner keeps the nest dangerous.
        if (cfg.spawner) {
            BlockPos spot = findFloor(world, cx + 2, cz + 2, cy - ry - 1, cy + ry);
            if (spot != null) {
                world.setBlockState(spot, Blocks.MOB_SPAWNER.getDefaultState(), 2);
                TileEntity tile = world.getTileEntity(spot);
                if (tile instanceof TileEntityMobSpawner) {
                    ((TileEntityMobSpawner) tile).getSpawnerBaseLogic()
                            .setEntityId(new ResourceLocation(Reference.MOD_ID, "symbiote_spawn"));
                }
            }
        }
        return true;
    }

    private static IBlockState shellBlock(Random random, IBlockState original) {
        int roll = random.nextInt(100);
        if (roll < 45) return original;
        if (roll < 75) return Blocks.NETHER_WART_BLOCK.getDefaultState();
        if (roll < 90) return Blocks.SOUL_SAND.getDefaultState();
        if (roll < 97) return Blocks.COAL_BLOCK.getDefaultState();
        return ModBlocks.METEOR_ROCK.getDefaultState();
    }

    /** The first air block with a solid block under it, scanning downward, or null. */
    private static BlockPos findFloor(World world, int x, int z, int minY, int maxY) {
        for (int y = maxY; y > minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (world.isAirBlock(pos) && world.isAirBlock(pos.up()) && world.getBlockState(pos.down()).getMaterial().isSolid()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean touchesLiquid(World world, int cx, int cy, int cz, int rx, int ry) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dy = -ry; dy <= ry; dy++) {
                for (int dz = -rx; dz <= rx; dz++) {
                    if (world.getBlockState(new BlockPos(cx + dx, cy + dy, cz + dz)).getMaterial().isLiquid()) return true;
                }
            }
        }
        return false;
    }
}
