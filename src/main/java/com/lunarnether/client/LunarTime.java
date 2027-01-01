package com.lunarnether.client;

import net.minecraft.world.World;


public final class LunarTime {
    private static final long LUNAR_DAY = 24000L * 8L;

    private LunarTime() {
    }


    public static float now(World world, float partialTicks) {
        long total = world.getTotalWorldTime();
        double t = (total + partialTicks) / (double) LUNAR_DAY;
        return (float) (t - Math.floor(t));
    }


    public static int moonPhase(World world) {
        long total = world.getTotalWorldTime();
        return (int) ((total / (24000L)) % 8L);
    }
}

