package com.lunarnether.mixin;

import com.lunarnether.client.NetherSkyRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.client.IRenderHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only visual hooks for the vanilla nether provider. The dimension type
 * (-1 -> DimensionType.NETHER) and the provider class are left untouched so all
 * mods that key off DimensionType.NETHER keep working; only the sky/brightness
 * above the lunar ceiling is overridden.
 */
@Mixin(WorldProvider.class)
public class WorldProviderMixin {
    @Shadow(remap = false)
    private IRenderHandler skyRenderer;

    @Shadow
    protected World world;

    @Unique
    private NetherSkyRenderer lunarSkyRenderer;

    @Unique
    private boolean lunarAboveCeiling() {
        WorldProvider self = (WorldProvider) (Object) this;
        if (self.getDimension() != -1 || world == null || !world.isRemote) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player != null && mc.player.posY > 127.0D;
    }

    @Inject(method = "getSkyRenderer", at = @At("HEAD"), cancellable = true, remap = false)
    private void lunarGetSkyRenderer(CallbackInfoReturnable<IRenderHandler> cir) {
        // Only provide the lunar sky when nobody (including another mod) has set one.
        if (skyRenderer == null && lunarAboveCeiling()) {
            if (lunarSkyRenderer == null) {
                lunarSkyRenderer = new NetherSkyRenderer();
            }
            cir.setReturnValue(lunarSkyRenderer);
        }
    }

    @Inject(method = "getSunBrightness", at = @At("HEAD"), cancellable = true, remap = false)
    private void lunarGetSunBrightness(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (lunarAboveCeiling()) {
            float lightLevel = lunarLightLevel(((WorldProvider) (Object) this).getWorldTime());
            cir.setReturnValue(0.2F + lightLevel * 0.8F);
        }
    }

    @Inject(method = "calculateCelestialAngle", at = @At("HEAD"), cancellable = true)
    private void lunarCelestialAngle(long worldTime, float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (lunarAboveCeiling()) {
            cir.setReturnValue((float) (worldTime % 24000L) / 24000.0F);
        }
    }

    @Inject(method = "isDaytime", at = @At("HEAD"), cancellable = true, remap = false)
    private void lunarIsDaytime(CallbackInfoReturnable<Boolean> cir) {
        if (lunarAboveCeiling()) {
            long worldTime = ((WorldProvider) (Object) this).getWorldTime();
            float rotationAngle = ((float) (worldTime % 24000L) / 24000.0F) * 360.0F;
            cir.setReturnValue(rotationAngle > 90.0F && rotationAngle < 270.0F);
        }
    }

    @Unique
    private static float lunarLightLevel(long worldTime) {
        float dayProgress = (float) (worldTime % 24000L) / 24000.0F;
        float rotationAngle = dayProgress * 360.0F;
        if (rotationAngle <= 180.0F) {
            return rotationAngle / 180.0F;
        }
        return (360.0F - rotationAngle) / 180.0F;
    }
}
