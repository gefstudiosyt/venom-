package com.venommod.venom.init;

import com.venommod.venom.Reference;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID)
public final class ModSounds {
    public static final SoundEvent SYMBIOTE_WHISPER = create("symbiote_whisper");
    public static final SoundEvent SYMBIOTE_BOND = create("symbiote_bond");
    public static final SoundEvent SYMBIOTE_RETRACT = create("symbiote_retract");
    private ModSounds() {}
    private static SoundEvent create(String name) {
        ResourceLocation id = new ResourceLocation(Reference.MOD_ID, name);
        return new SoundEvent(id).setRegistryName(id);
    }
    @SubscribeEvent public static void register(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(SYMBIOTE_WHISPER, SYMBIOTE_BOND, SYMBIOTE_RETRACT);
    }
}
