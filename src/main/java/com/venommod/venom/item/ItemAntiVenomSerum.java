package com.venommod.venom.item;
import com.venommod.venom.capability.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;
public class ItemAntiVenomSerum extends Item {
    public ItemAntiVenomSerum() { setMaxStackSize(1); }
    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && player.hasCapability(CapabilityHandler.SYMBIOTE, null)) {
            ISymbiote cap = player.getCapability(CapabilityHandler.SYMBIOTE, null);
            cap.setType(SymbioteType.ANTI_VENOM); cap.setPhase(BondPhase.PHASE_2); cap.setSuitActive(true); cap.setBondTicks(com.venommod.venom.logic.BondProgression.ticksForPhase(2));
            CapabilityHandler.sync(player); if (!player.capabilities.isCreativeMode) stack.shrink(1);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
