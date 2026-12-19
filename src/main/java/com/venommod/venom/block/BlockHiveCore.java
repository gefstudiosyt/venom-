package com.venommod.venom.block;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.tile.TileHiveCore;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/**
 * The Hive Core. Interactions (owner only; the first bonded player to use it claims it):
 * empty hand = status; sneak + empty hand = store the nearest slug; Rotten Flesh = release a stored slug;
 * Biomass Clump = bank it; sneak + Clump = move 20 of your own biomass into the bank;
 * sneak + Rotten Flesh = take 20 biomass out; Diamond = upgrade; Slime Ball = start the fusion chamber.
 */
public class BlockHiveCore extends BlockContainer {
    private static final int TRANSFER = 20;

    public BlockHiveCore() {
        super(Material.ROCK);
        setHardness(4.0F);
        setResistance(20.0F);
        setLightLevel(0.3F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileHiveCore();
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileHiveCore && !world.isRemote) ((TileHiveCore) te).releaseAll();
        super.breakBlock(world, pos, state);
    }

    private static void say(EntityPlayer player, String text) {
        player.sendStatusMessage(new TextComponentString("\u00a75[Hive] \u00a7f" + text), true);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hx, float hy, float hz) {
        if (world.isRemote) return true;
        if (hand != EnumHand.MAIN_HAND) return true;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileHiveCore)) return true;
        TileHiveCore core = (TileHiveCore) te;
        if (!VenomConfig.hiveCore.enabled) {
            say(player, "Hive cores are disabled in the config.");
            return true;
        }
        ISymbiote cap = player.hasCapability(CapabilityHandler.SYMBIOTE, null)
                ? player.getCapability(CapabilityHandler.SYMBIOTE, null) : null;

        if (core.getOwner() == null) {
            if (cap == null || cap.getType() == SymbioteType.NONE) {
                say(player, "Only a bonded host can claim a hive core.");
                return true;
            }
            core.setOwner(player.getUniqueID());
            say(player, "The hive core awakens and claims you as its master.");
            return true;
        }
        if (!core.getOwner().equals(player.getUniqueID())) {
            say(player, "This core belongs to another host.");
            return true;
        }
        if (cap == null) return true;

        boolean royal = cap.getType() == SymbioteType.ROYAL;
        ItemStack held = player.getHeldItem(hand);
        boolean sneaking = player.isSneaking();

        if (held.getItem() == ModItems.BIOMASS_CLUMP) {
            if (sneaking) {
                int moved = Math.min(TRANSFER, cap.getBiomass());
                int added = core.deposit(moved);
                cap.setBiomass(cap.getBiomass() - added);
                CapabilityHandler.sync(player);
                say(player, "Moved " + added + " biomass into the bank (" + core.getBank() + ").");
            } else {
                int added = core.deposit(VenomConfig.nest.clumpBiomass);
                if (added <= 0) {
                    say(player, "The bank is full.");
                } else {
                    if (!player.capabilities.isCreativeMode) held.shrink(1);
                    say(player, "The bank now holds " + core.getBank() + " biomass.");
                }
            }
            return true;
        }
        if (held.getItem() == Items.ROTTEN_FLESH) {
            if (sneaking) {
                int taken = core.withdraw(TRANSFER);
                int room = Math.max(0, VenomConfig.biomass.maxBiomass - cap.getBiomass());
                int give = Math.min(taken, room);
                core.deposit(taken - give);
                cap.setBiomass(cap.getBiomass() + give);
                CapabilityHandler.sync(player);
                say(player, "Took " + give + " biomass from the bank (" + core.getBank() + " left).");
            } else if (core.release()) {
                say(player, "A slug crawls out of the core (" + core.getStoredCount() + " still stored).");
            } else {
                say(player, "Nothing to release, or no room for it.");
            }
            return true;
        }
        if (held.getItem() == Items.DIAMOND) {
            int max = core.maxLevel(royal);
            if (core.getLevel() >= max) {
                say(player, royal ? "The Royal Hive Core is fully grown." : "The core is at its highest level"
                        + " (a Royal host can grow it one level further).");
                return true;
            }
            int cost = core.upgradeCost();
            if (core.getBank() < cost) {
                say(player, "Growing the core to level " + (core.getLevel() + 1) + " needs " + cost
                        + " biomass in the bank (" + core.getBank() + ").");
                return true;
            }
            core.withdraw(cost);
            core.upgrade();
            if (!player.capabilities.isCreativeMode) held.shrink(1);
            say(player, core.getLevel() == 4 ? "The core becomes a Royal Hive Core!"
                    : "The core grows to level " + core.getLevel() + ".");
            return true;
        }
        if (held.getItem() == Items.SLIME_BALL) {
            String result = core.startFusion(player, royal);
            if (core.isFusing() && !player.capabilities.isCreativeMode) held.shrink(1);
            say(player, result);
            return true;
        }

        if (sneaking && held.isEmpty()) {
            EntityBabySymbioteSlug best = null;
            double bestDistance = 36.0D;
            for (EntityBabySymbioteSlug slug : world.getEntitiesWithinAABB(EntityBabySymbioteSlug.class,
                    new AxisAlignedBB(pos).grow(6.0D))) {
                if (slug.isEntityAlive() && slug.isOwnedBy(player.getUniqueID())
                        && slug.getDistanceSq(pos) < bestDistance) {
                    best = slug;
                    bestDistance = slug.getDistanceSq(pos);
                }
            }
            if (best == null) say(player, "None of your slugs is close enough.");
            else if (core.store(best)) say(player, "Slug stored (" + core.getStoredCount() + "/" + core.slugCapacity() + ").");
            else say(player, "The pen is full (" + core.slugCapacity() + ") or the slug is busy.");
            return true;
        }

        say(player, "Level " + core.getLevel() + (core.getLevel() == 4 ? " (Royal)" : "") + " | bank " + core.getBank()
                + "/" + VenomConfig.hiveCore.bankMax + " | slugs " + core.getStoredCount() + "/" + core.slugCapacity()
                + " | radius " + core.radius());
        return true;
    }
}
