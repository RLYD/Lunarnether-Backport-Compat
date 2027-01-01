package com.lunarnether.compat;

import com.lunarnether.gen.ModBiomes;
import git.jbredwards.nether_api.api.event.NetherAPIFogColorEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;


public final class NetherApiCompat {
    private NetherApiCompat() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new NetherApiCompat());
    }

    @SubscribeEvent
    public void onFogColor(NetherAPIFogColorEvent.Nether event) {
        if (ModBiomes.OUTROCKS == null || event.world == null) {
            return;
        }
        if (event.biome == ModBiomes.OUTROCKS) {

            double c = 64.0D / 255.0D;
            event.fogR = c;
            event.fogG = c;
            event.fogB = c;
        }
    }
}

