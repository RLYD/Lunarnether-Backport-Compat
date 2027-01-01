package com.lunarnether.mixin;

import com.lunarnether.gen.LunarHeight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class NetherFogMixin {

    @Inject(method = "setupFog", at = @At("HEAD"))
    private void modifyNetherFog(int fogMode, float partialTicks, CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity entity = mc.getRenderViewEntity();

        if (entity != null && LunarHeight.isLunarPos(entity.world, entity.posX, entity.posY, entity.posZ)) {

            GlStateManager.disableFog();

        }
    }


    @Inject(method = "setupFog", at = @At("RETURN"))
    private void ensureNoFogInHighNether(int fogMode, float partialTicks, CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity entity = mc.getRenderViewEntity();

        if (entity != null && LunarHeight.isLunarPos(entity.world, entity.posX, entity.posY, entity.posZ)) {


            GlStateManager.disableFog();
        }
    }
}

