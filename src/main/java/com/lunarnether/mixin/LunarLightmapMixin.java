package com.lunarnether.mixin;

import com.lunarnether.gen.LunarHeight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Mixin(EntityRenderer.class)
public class LunarLightmapMixin {
    private static boolean lunar$isLunarSky() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            return false;
        }
        EntityPlayerSP p = mc.player;
        return LunarHeight.isLunarPos(mc.world, p.posX, p.posY, p.posZ);
    }

    @Redirect(method = "updateLightmap",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/World;getSunBrightness(F)F"))
    private float lunar$sunBrightness(World world, float partialTicks) {
        if (lunar$isLunarSky()) {
            return 1.0F;
        }
        return world.getSunBrightness(partialTicks);
    }

    @Redirect(method = "updateLightmap",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/WorldProvider;getLightBrightnessTable()[F"))
    private float[] lunar$brightnessTable(WorldProvider provider) {
        if (lunar$isLunarSky()) {
            float[] table = new float[16];
            for (int i = 0; i < 16; i++) {

                table[i] = 1.0F;
            }
            return table;
        }
        return provider.getLightBrightnessTable();
    }
}

