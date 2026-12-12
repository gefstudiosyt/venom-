package com.venommod.venom.item;

import java.util.List;
import javax.annotation.Nullable;

import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.logic.SymbioteManager;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ItemSymbioteVial extends Item {
    public ItemSymbioteVial() { setMaxStackSize(1); }

    public static void setType(ItemStack stack, SymbioteType type) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) tag = new NBTTagCompound();
        tag.setString("SymbioteType", (type == null || type == SymbioteType.NONE ? SymbioteType.VENOM : type).name());
        stack.setTagCompound(tag);
    }

    public static SymbioteType getType(ItemStack stack) {
        return stack.hasTagCompound() ? SymbioteType.fromName(stack.getTagCompound().getString("SymbioteType")) : SymbioteType.VENOM;
    }

    /** Drinking the vial bonds an unbonded player with the stored symbiote. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && SymbioteManager.bond(player, getType(stack)) && !player.capabilities.isCreativeMode) {
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, new ItemStack(ModItems.EMPTY_VIAL));
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(getType(stack).getDisplayName() + " symbiote");
    }
}
