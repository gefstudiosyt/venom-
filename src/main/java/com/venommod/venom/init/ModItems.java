package com.venommod.venom.init;
import com.venommod.venom.*;
import com.venommod.venom.item.*;
import net.minecraft.item.Item;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ModItems {
    public static final Item VENOM_LOGO = new ItemVenomLogo().setRegistryName(Reference.MOD_ID,"venom_logo").setTranslationKey("venom.venom_logo");
    public static final Item EMPTY_VIAL = new ItemEmptyVial().setRegistryName(Reference.MOD_ID,"empty_vial").setTranslationKey("venom.empty_vial").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item SYMBIOTE_VIAL = new ItemSymbioteVial().setRegistryName(Reference.MOD_ID,"symbiote_vial").setTranslationKey("venom.symbiote_vial").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item TENDRIL_INJECTOR = new ItemTendrilInjector().setRegistryName(Reference.MOD_ID,"tendril_injector").setTranslationKey("venom.tendril_injector").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item ANTI_VENOM_SERUM = new ItemAntiVenomSerum().setRegistryName(Reference.MOD_ID,"anti_venom_serum").setTranslationKey("venom.anti_venom_serum").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item SONIC_BELL = new ItemSonicBell().setRegistryName(Reference.MOD_ID,"sonic_bell").setTranslationKey("venom.sonic_bell").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item BIOMASS_CLUMP = new ItemBiomassClump().setRegistryName(Reference.MOD_ID,"biomass_clump").setTranslationKey("venom.biomass_clump").setCreativeTab(CreativeTabVenom.INSTANCE);
    public static final Item ANCIENT_HEART = new ItemAncientHeart().setRegistryName(Reference.MOD_ID,"ancient_heart").setTranslationKey("venom.ancient_heart").setCreativeTab(CreativeTabVenom.INSTANCE);
    private ModItems() {}
    @SubscribeEvent public static void register(RegistryEvent.Register<Item> event) { event.getRegistry().registerAll(VENOM_LOGO, EMPTY_VIAL, SYMBIOTE_VIAL, TENDRIL_INJECTOR, ANTI_VENOM_SERUM, SONIC_BELL, BIOMASS_CLUMP, ANCIENT_HEART); }
    @Mod.EventBusSubscriber(modid=Reference.MOD_ID, value=Side.CLIENT)
    public static class Models {
        @SubscribeEvent public static void registerModels(ModelRegistryEvent event) {
            register(VENOM_LOGO); register(EMPTY_VIAL); register(SYMBIOTE_VIAL); register(TENDRIL_INJECTOR); register(ANTI_VENOM_SERUM); register(SONIC_BELL); register(BIOMASS_CLUMP); register(ANCIENT_HEART);
        }
        private static void register(Item item) { ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory")); }
    }
}
