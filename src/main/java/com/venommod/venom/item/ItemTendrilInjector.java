package com.venommod.venom.item;
import com.venommod.venom.logic.AbilityHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;
public class ItemTendrilInjector extends Item {
    public ItemTendrilInjector() { setMaxStackSize(1); setMaxDamage(128); }
    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) { AbilityHandler.tendrilBurst(player); stack.damageItem(1, player); player.getCooldownTracker().setCooldown(this, 40); }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
