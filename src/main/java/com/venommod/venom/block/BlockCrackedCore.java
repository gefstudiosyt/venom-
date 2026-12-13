package com.venommod.venom.block;

import java.util.Random;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityAncientSymbiote;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A cracked meteor core. It holds no symbiote: when a survival player comes near (see
 * boss.awakenRange) or when it is broken, the Ancient Symbiote hatches from it.
 */
public class BlockCrackedCore extends Block {
    public BlockCrackedCore() {
        super(Material.ROCK);
        setHardness(6F);
        setResistance(20F);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.5F);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote) world.scheduleUpdate(pos, this, 20);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote) return;
        double range = VenomConfig.boss.awakenRange;
        if (range <= 0.0D) return;                       // only breaking the core wakes it
        EntityPlayer player = world.getClosestPlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, range, false);
        if (player != null && EntityAncientSymbiote.canAwaken(world)) {
            world.setBlockToAir(pos);                    // breakBlock below hatches the boss
        } else {
            world.scheduleUpdate(pos, this, player != null ? 100 : 20);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (world.isRemote) return;
        if (!EntityAncientSymbiote.awaken(world, pos)) {
            EntityPlayer nearest = world.getClosestPlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 16.0D, false);
            if (nearest != null) {
                nearest.sendStatusMessage(new TextComponentString("The core crumbles. Nothing answers."), true);
            }
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (rand.nextInt(3) == 0) {
            world.spawnParticle(EnumParticleTypes.PORTAL, pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D,
                    (rand.nextDouble() - 0.5D) * 0.6D, rand.nextDouble() * 0.5D, (rand.nextDouble() - 0.5D) * 0.6D);
        }
    }
}
