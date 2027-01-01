package com.lunarnether.mixin;

import com.lunarnether.client.LunarTime;
import com.lunarnether.client.NetherSkyRenderer;
import com.lunarnether.gen.LunarHeight;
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
        return mc.player != null && LunarHeight.isLunarPos(world, mc.player.posX, mc.player.posY, mc.player.posZ);
    }

    @Inject(method = "getSkyRenderer", at = @At("HEAD"), cancellable = true, remap = false)
    private void lunarGetSkyRenderer(CallbackInfoReturnable<IRenderHandler> cir) {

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
            float lightLevel = lunarLightLevel(world, partialTicks);
            cir.setReturnValue(0.2F + lightLevel * 0.8F);
        }
    }

    @Inject(method = "calculateCelestialAngle", at = @At("HEAD"), cancellable = true)
    private void lunarCelestialAngle(long worldTime, float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (lunarAboveCeiling()) {
            cir.setReturnValue(LunarTime.now(world, partialTicks));
        }
    }

    @Inject(method = "isDaytime", at = @At("HEAD"), cancellable = true, remap = false)
    private void lunarIsDaytime(CallbackInfoReturnable<Boolean> cir) {
        if (lunarAboveCeiling()) {
            float angle = LunarTime.now(world, 1.0F) * 360.0F;
            cir.setReturnValue(angle > 90.0F && angle < 270.0F);
        }
    }

    @Unique
    private static float lunarLightLevel(World world, float partialTicks) {
        float angle = LunarTime.now(world, partialTicks) * 360.0F;
        if (angle <= 180.0F) {
            return angle / 180.0F;
        }
        return (360.0F - angle) / 180.0F;
    }
}

