package com.venommod.venom.item;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.logic.WeaknessHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

/** A loud bell: every suited symbiote host in range is forced to retract. */
public class ItemSonicBell extends Item {
    public ItemSonicBell() { setMaxStackSize(1); }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote) {
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_NOTE_BELL, SoundCategory.PLAYERS, 3.0F, 1.0F);
            WeaknessHandler.retractNear(world, player.posX, player.posY, player.posZ,
                    VenomConfig.weakness.soundRadius, "The sonic toll tears the symbiote away!");
            player.getCooldownTracker().setCooldown(this, 60);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }
}
