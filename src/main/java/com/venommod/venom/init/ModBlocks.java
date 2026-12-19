package com.venommod.venom.init;
import com.venommod.venom.*;
import com.venommod.venom.block.*;
import com.venommod.venom.tile.TileContainmentVat;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
@Mod.EventBusSubscriber(modid=Reference.MOD_ID)
public final class ModBlocks {
    public static final Block METEOR_ROCK = new BlockMeteorRock().setRegistryName(Reference.MOD_ID,"meteor_rock").setTranslationKey("venom.meteor_rock").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Block SYMBIOTE_CORE = new BlockSymbioteCore().setRegistryName(Reference.MOD_ID,"symbiote_core").setTranslationKey("venom.symbiote_core").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Block CONTAINMENT_VAT = new BlockContainmentVat().setRegistryName(Reference.MOD_ID,"containment_vat").setTranslationKey("venom.containment_vat").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Block HIVE_CORE = new com.venommod.venom.block.BlockHiveCore().setRegistryName(Reference.MOD_ID,"hive_core").setTranslationKey("venom.hive_core").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Block CRACKED_CORE = new BlockCrackedCore().setRegistryName(Reference.MOD_ID,"cracked_symbiote_core").setTranslationKey("venom.cracked_symbiote_core").setCreativeTab(CreativeTabVenom.INSTANCE);
    private ModBlocks() {}
    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> e) {
        e.getRegistry().registerAll(METEOR_ROCK, SYMBIOTE_CORE, CONTAINMENT_VAT, CRACKED_CORE, HIVE_CORE);
        GameRegistry.registerTileEntity(com.venommod.venom.tile.TileHiveCore.class, new ResourceLocation(Reference.MOD_ID,"hive_core"));
        GameRegistry.registerTileEntity(TileContainmentVat.class, new ResourceLocation(Reference.MOD_ID,"containment_vat"));
    }
    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> e) {
        e.getRegistry().register(new ItemBlock(METEOR_ROCK).setRegistryName(METEOR_ROCK.getRegistryName()));
        e.getRegistry().register(new ItemBlock(SYMBIOTE_CORE).setRegistryName(SYMBIOTE_CORE.getRegistryName()));
        e.getRegistry().register(new ItemBlock(CONTAINMENT_VAT).setRegistryName(CONTAINMENT_VAT.getRegistryName()));
        e.getRegistry().register(new ItemBlock(CRACKED_CORE).setRegistryName(CRACKED_CORE.getRegistryName()));
        e.getRegistry().register(new ItemBlock(HIVE_CORE).setRegistryName(HIVE_CORE.getRegistryName()));
    }
    @Mod.EventBusSubscriber(modid=Reference.MOD_ID, value=Side.CLIENT)
    public static class Models {
        @SubscribeEvent public static void registerModels(ModelRegistryEvent e) { register(METEOR_ROCK); register(SYMBIOTE_CORE); register(CONTAINMENT_VAT); register(CRACKED_CORE); register(HIVE_CORE); }
        private static void register(Block b) { ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(b), 0, new ModelResourceLocation(b.getRegistryName(), "inventory")); }
    }
}
