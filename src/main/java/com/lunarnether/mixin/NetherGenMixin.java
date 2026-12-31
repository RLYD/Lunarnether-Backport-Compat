package com.lunarnether.mixin;

import com.lunarnether.gen.LunarTerrainGenerator;
import com.lunarnether.gen.PrimerBlockAccessor;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorHell;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast path for the vanilla / subclassed ChunkGeneratorHell. All actual logic
 * lives in LunarTerrainGenerator, which is also driven by LunarWorldGenerator
 * when another mod replaces the chunk generator entirely.
 */
@Mixin(value = ChunkGeneratorHell.class)
public class NetherGenMixin {
    @Shadow
    @Final
    private World world;

    @Inject(method = "prepareHeights", at = @At("RETURN"))
    private void lunarPrepareHeights(int chunkX, int chunkZ, ChunkPrimer primer, CallbackInfo ci) {
        LunarTerrainGenerator.generateTerrain(
                new PrimerBlockAccessor(primer, world.getSeed()), chunkX, chunkZ);
    }

    @Inject(method = "buildSurfaces", at = @At("RETURN"))
    private void lunarBuildSurfaces(int chunkX, int chunkZ, ChunkPrimer primer, CallbackInfo ci) {
        LunarTerrainGenerator.replaceCeiling(new PrimerBlockAccessor(primer, world.getSeed()));
    }
}
