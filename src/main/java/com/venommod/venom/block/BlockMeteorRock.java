package com.venommod.venom.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class BlockMeteorRock extends Block {
    public BlockMeteorRock() {
        super(Material.ROCK);
        setHardness(3.0F);
        setResistance(8.0F);
        setHarvestLevel("pickaxe", 1);
    }

    /** Freshly crashed meteor rock keeps smoking. */
    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (world.isAirBlock(pos.up()) && rand.nextInt(3) == 0) {
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + 0.2D + rand.nextDouble() * 0.6D,
                    pos.getY() + 1.0D, pos.getZ() + 0.2D + rand.nextDouble() * 0.6D, 0.0D, 0.03D, 0.0D);
        }
    }
}
