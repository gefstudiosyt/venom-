package com.venommod.venom.block;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.item.ItemSymbioteVial;
import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.tile.TileContainmentVat;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
public class BlockContainmentVat extends BlockContainer {
    public BlockContainmentVat() { super(Material.IRON); setHardness(3.5F); setResistance(10F); }
    @Override public TileEntity createNewTileEntity(World world, int meta) { return new TileContainmentVat(); }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        TileEntity te = world.getTileEntity(pos); if (!(te instanceof TileContainmentVat)) return false;
        if (world.isRemote) return true;
        TileContainmentVat vat = (TileContainmentVat) te; ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == ModItems.SYMBIOTE_VIAL && !vat.isFilled()) {
            vat.setStoredType(ItemSymbioteVial.getType(held));
            replaceHeld(player, hand, held, new ItemStack(ModItems.EMPTY_VIAL));
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Symbiote stored.")); return true;
        }
        if (held.getItem() == ModItems.EMPTY_VIAL && vat.isFilled()) {
            ItemStack vial = new ItemStack(ModItems.SYMBIOTE_VIAL); ItemSymbioteVial.setType(vial, vat.getStoredType());
            vat.setStoredType(SymbioteType.NONE); replaceHeld(player, hand, held, vial);
            player.sendMessage(new net.minecraft.util.text.TextComponentString("Symbiote extracted.")); return true;
        }
        return true;
    }
    private void replaceHeld(EntityPlayer player, EnumHand hand, ItemStack held, ItemStack replacement) {
        if (player.capabilities.isCreativeMode || held.getCount() == 1) player.setHeldItem(hand, replacement);
        else { held.shrink(1); if (!player.inventory.addItemStackToInventory(replacement)) player.dropItem(replacement, false); }
    }
}
