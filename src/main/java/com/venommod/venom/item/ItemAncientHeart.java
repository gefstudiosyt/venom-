package com.venommod.venom.item;

import com.venommod.venom.capability.CapabilityHandler;
import com.venommod.venom.capability.ISymbiote;
import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.logic.BiomassHandler;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/** The Ancient Symbiote's reward: it speeds up the bond, feeds the symbiote and heals the host. */
public class ItemAncientHeart extends Item {
    public ItemAncientHeart() {
        setMaxStackSize(1);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) return new ActionResult<ItemStack>(EnumActionResult.PASS, stack);
        if (!ThrallHelper.isBondedPlayer(player)) {
            player.sendStatusMessage(new TextComponentString("The heart pulses, but finds nothing to join."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
        cap.setBondTicks(cap.getBondTicks() + VenomConfig.boss.rewardBondTicks);
        BiomassHandler.add(player, VenomConfig.boss.rewardBiomass);
        player.heal(player.getMaxHealth());
        CapabilityHandler.sync(player);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        player.sendMessage(new TextComponentString("§5[" + cap.getType().getDisplayName()
                + "] §fThe old heart beats inside us. We remember everything."));
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
