package com.venommod.venom.item;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.logic.BiomassHandler;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/** A lump of raw symbiote tissue. A bonded host absorbs it as biomass. */
public class ItemBiomassClump extends Item {
    public ItemBiomassClump() {
        setMaxStackSize(64);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) return new ActionResult<ItemStack>(EnumActionResult.PASS, stack);
        if (!ThrallHelper.isBondedPlayer(player)) {
            player.sendStatusMessage(new TextComponentString("Nothing in you can use this."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        if (!VenomConfig.biomass.enabled) {
            player.sendStatusMessage(new TextComponentString("The biomass system is turned off."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        if (BiomassHandler.get(player) >= VenomConfig.biomass.maxBiomass) {
            player.sendStatusMessage(new TextComponentString("The symbiote is full."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        BiomassHandler.add(player, VenomConfig.nest.clumpBiomass);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        player.sendStatusMessage(new TextComponentString("The symbiote feeds. +" + VenomConfig.nest.clumpBiomass + " biomass."), true);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
