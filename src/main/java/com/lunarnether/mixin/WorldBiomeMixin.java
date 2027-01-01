package com.lunarnether.mixin;

import com.lunarnether.gen.ModBiomes;
import com.lunarnether.gen.LunarHeight;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(World.class)
public abstract class WorldBiomeMixin {
    @Shadow
    @Final
    public WorldProvider provider;

    @Inject(method = "getBiome", at = @At("HEAD"), cancellable = true)
    private void lunarGetBiome(BlockPos pos, CallbackInfoReturnable<Biome> cir) {
        if (pos != null && provider != null && provider.getDimension() == -1
                && LunarHeight.isLunarY((World) (Object) this, pos.getY()) && ModBiomes.OUTROCKS != null) {
            cir.setReturnValue(ModBiomes.OUTROCKS);
        }
    }
}

