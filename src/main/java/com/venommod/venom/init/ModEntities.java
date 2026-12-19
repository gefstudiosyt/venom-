package com.venommod.venom.init;

import com.venommod.venom.MainMod;
import com.venommod.venom.Reference;
import com.venommod.venom.entity.EntityBabySymbioteSlug;
import com.venommod.venom.entity.EntitySymbiote;
import com.venommod.venom.entity.EntitySymbioteSlug;
import com.venommod.venom.entity.EntitySymbioteSpike;
import com.venommod.venom.entity.EntityTendril;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.EntityRegistry;

public final class ModEntities {
    private ModEntities() {}

    public static void register() {
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "symbiote"),
                EntitySymbiote.class, "symbiote", 1, MainMod.instance, 64, 3, true, 0x050505, 0xE8E8E8);
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "tendril"),
                EntityTendril.class, "tendril", 2, MainMod.instance, 64, 2, true);
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "spike"),
                EntitySymbioteSpike.class, "spike", 3, MainMod.instance, 64, 2, true);
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "symbiote_slug"),
                EntitySymbioteSlug.class, "symbiote_slug", 4, MainMod.instance, 48, 3, true, 0x101010, 0xB0B0B0);
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "baby_symbiote_slug"),
                EntityBabySymbioteSlug.class, "baby_symbiote_slug", 5, MainMod.instance, 48, 3, true);

        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "symbiote_spawn"),
                com.venommod.venom.entity.EntitySymbioteSpawn.class, "symbiote_spawn", 6, MainMod.instance,
                48, 3, true, 0x181020, 0x7A3CFF);
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "ancient_symbiote"),
                com.venommod.venom.entity.EntityAncientSymbiote.class, "ancient_symbiote", 7, MainMod.instance,
                96, 3, true, 0x120818, 0xD8C8A0);

        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "corrupted_symbiote"),
                com.venommod.venom.entity.EntityCorruptedSymbiote.class, "corrupted_symbiote", 8, MainMod.instance,
                64, 3, true, 0x1A0508, 0xC02030);

        // Keep the rare natural encounters for wild, unbonded symbiote slugs.
        EntityRegistry.addSpawn(EntitySymbioteSlug.class, 3, 1, 2, EnumCreatureType.MONSTER,
                Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.ROOFED_FOREST,
                Biomes.SWAMPLAND, Biomes.TAIGA);
    }
}
