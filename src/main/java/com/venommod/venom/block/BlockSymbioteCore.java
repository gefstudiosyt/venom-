package com.venommod.venom.block;

import java.util.Random;

import com.venommod.venom.entity.EntitySymbiote;
import com.venommod.venom.init.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Breaking the core (by hand or explosion) releases a living symbiote. */
public class BlockSymbioteCore extends Block {
    public BlockSymbioteCore() {
        super(Material.ROCK);
        setHardness(4F);
        setResistance(12F);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.2F);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public void onBlockDestroyedByPlayer(World world, BlockPos pos, IBlockState state) {
        release(world, pos);
    }

    @Override
    public void onBlockDestroyedByExplosion(World world, BlockPos pos, Explosion explosion) {
        release(world, pos);
    }

    private static void release(World world, BlockPos pos) {
        if (world.isRemote) return;
        EntitySymbiote symbiote = new EntitySymbiote(world);
        symbiote.setPosition(pos.getX() + 0.5D, pos.getY() + 0.2D, pos.getZ() + 0.5D);
        symbiote.setSymbioteType(EntitySymbiote.rollVariant(world.rand));
        world.spawnEntity(symbiote);
        world.playSound(null, pos, ModSounds.SYMBIOTE_BOND, SoundCategory.BLOCKS, 1.0F, 0.6F);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                    pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 25, 0.4D, 0.4D, 0.4D, 0.02D);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (world.isAirBlock(pos.up()) && rand.nextInt(4) == 0) {
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + 0.3D + rand.nextDouble() * 0.4D,
                    pos.getY() + 1.0D, pos.getZ() + 0.3D + rand.nextDouble() * 0.4D, 0.0D, 0.03D, 0.0D);
        }
    }
}
