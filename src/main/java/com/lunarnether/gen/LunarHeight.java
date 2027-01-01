package com.lunarnether.gen;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import java.util.Arrays;


public final class LunarHeight {
    private static final int SAMPLE_STEP = 4;

    private LunarHeight() {
    }


    public static int defaultStart() {
        return LunarTerrainGenerator.DEFAULT_CEILING_Y + 1;
    }


    public static int fallbackStart(World world) {
        if (world == null) {
            return defaultStart();
        }
        int actual = world.getActualHeight();

        if (actual > 128) {
            return actual - 1;
        }
        return defaultStart();
    }


    public static boolean isLunarY(World world, int y) {
        if (world == null || world.provider == null || world.provider.getDimension() != -1) {
            return false;
        }
        return y >= startY(world);
    }


    public static int startY(World world) {
        if (world == null) {
            return defaultStart();
        }
        int fallback = fallbackStart(world);
        if (world.playerEntities == null || world.playerEntities.isEmpty()) {
            return fallback;
        }
        net.minecraft.entity.player.EntityPlayer p = world.playerEntities.get(0);
        return startY(world, (int) Math.floor(p.posX) >> 4, (int) Math.floor(p.posZ) >> 4, fallback);
    }

    public static int startY(World world, int chunkX, int chunkZ, int fallback) {
        if (world == null || world.getChunkProvider() == null) {
            return fallback;
        }
        Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
        if (chunk == null) {
            return fallback;
        }
        int[] tops = new int[(16 / SAMPLE_STEP) * (16 / SAMPLE_STEP)];
        int idx = 0;
        for (int sx = 0; sx < 16; sx += SAMPLE_STEP) {
            for (int sz = 0; sz < 16; sz += SAMPLE_STEP) {
                int top = -1;
                for (int y = 255; y >= 0; y--) {
                    IBlockState state = chunk.getBlockState(sx, y, sz);
                    if (state.getBlock() == net.minecraft.init.Blocks.AIR) {
                        continue;
                    }
                    if (LunarTerrainGenerator.isLunarBlock(state)) {

                        top = y + 1;
                    } else if (state.getBlock() == net.minecraft.init.Blocks.BEDROCK && top == -1) {

                        top = y + 1;
                    }
                    break;
                }
                if (top > 0) {
                    tops[idx++] = top;
                }
            }
        }
        if (idx == 0) {
            return fallback;
        }
        int[] valid = Arrays.copyOf(tops, idx);
        Arrays.sort(valid);


        return valid[0];
    }


    public static boolean isLunarPos(World world, double x, double y, double z) {
        if (world == null || world.provider == null || world.provider.getDimension() != -1) {
            return false;
        }
        int start = world.getChunkProvider() != null
                ? startY(world, (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, fallbackStart(world))
                : fallbackStart(world);
        return y >= start;
    }
}

