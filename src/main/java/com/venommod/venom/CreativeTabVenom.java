package com.venommod.venom;

import com.venommod.venom.capability.SymbioteType;
import com.venommod.venom.init.ModItems;
import com.venommod.venom.item.ItemSymbioteVial;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class CreativeTabVenom extends CreativeTabs {
    public static final CreativeTabVenom INSTANCE = new CreativeTabVenom();
    private CreativeTabVenom() { super(Reference.MOD_ID); }

    @SideOnly(Side.CLIENT)
    @Override
    public ItemStack createIcon() {
        Item icon = ForgeRegistries.ITEMS.getValue(new ResourceLocation(Reference.MOD_ID, "venom_logo"));
        return new ItemStack(icon == null || icon == Items.AIR ? Items.NETHER_STAR : icon);
    }

    /** Adds the spawn eggs and the Carnage / Anti-Venom vials to the tab. */
    @SideOnly(Side.CLIENT)
    @Override
    public void displayAllRelevantItems(NonNullList<ItemStack> list) {
        super.displayAllRelevantItems(list);
        String[] eggs = {"symbiote", "symbiote_slug", "symbiote_spawn", "ancient_symbiote", "corrupted_symbiote"};
        for (String name : eggs) {
            ItemStack egg = new ItemStack(Items.SPAWN_EGG);
            ItemMonsterPlacer.applyEntityIdToItemStack(egg, new ResourceLocation(Reference.MOD_ID, name));
            list.add(egg);
        }
        for (SymbioteType type : SymbioteType.values()) {
            if (type == SymbioteType.NONE || type == SymbioteType.VENOM) continue;
            ItemStack vial = new ItemStack(ModItems.SYMBIOTE_VIAL);
            ItemSymbioteVial.setType(vial, type);
            list.add(vial);
        }
    }
}
