package com.venommod.venom;

import org.apache.logging.log4j.Logger;
import com.venommod.venom.proxy.CommonProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = Reference.MOD_ID, name = Reference.NAME, version = Reference.VERSION,
     acceptedMinecraftVersions = Reference.MC_VERSION)
public class MainMod {
    @Mod.Instance(Reference.MOD_ID) public static MainMod instance;
    @SidedProxy(clientSide = Reference.CLIENT_PROXY, serverSide = Reference.COMMON_PROXY)
    public static CommonProxy proxy;
    public static Logger logger;

    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        proxy.preInit(event);
        logger.info("Venom symbiote systems initialized.");
    }
    @Mod.EventHandler public void init(FMLInitializationEvent event) { proxy.init(event); }
    @Mod.EventHandler public void postInit(FMLPostInitializationEvent event) { proxy.postInit(event); }
}
