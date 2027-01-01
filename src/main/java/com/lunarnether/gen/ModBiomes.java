package com.lunarnether.gen;

import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;


@Mod.EventBusSubscriber
public class ModBiomes {
    public static OutrocksBiome OUTROCKS;

    @SubscribeEvent
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        OUTROCKS = new OutrocksBiome();
        event.getRegistry().register(OUTROCKS);
        BiomeDictionary.addTypes(OUTROCKS,
                BiomeDictionary.Type.NETHER,
                BiomeDictionary.Type.HOT,
                BiomeDictionary.Type.DRY,
                BiomeDictionary.Type.DEAD,
                BiomeDictionary.Type.WASTELAND);
    }
}

