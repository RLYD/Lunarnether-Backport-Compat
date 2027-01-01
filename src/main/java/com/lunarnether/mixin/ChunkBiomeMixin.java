package com.lunarnether.mixin;

import com.lunarnether.gen.ModBiomes;
import com.lunarnether.gen.LunarHeight;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Chunk.class)
public abstract class ChunkBiomeMixin {
    @Shadow
    @Final
    private World world;

    @Inject(method = "getBiome", at = @At("HEAD"), cancellable = true)
    private void lunarGetBiome(BlockPos pos, BiomeProvider provider, CallbackInfoReturnable<Biome> cir) {
        if (pos != null && world != null && world.provider != null
                && LunarHeight.isLunarY(world, pos.getY()) && ModBiomes.OUTROCKS != null) {
            cir.setReturnValue(ModBiomes.OUTROCKS);
        }
    }
}

