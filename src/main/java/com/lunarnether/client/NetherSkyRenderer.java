package com.lunarnether.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.opengl.GL11;

public class NetherSkyRenderer extends IRenderHandler {
    private static final ResourceLocation NORTH = new ResourceLocation("lunarnether:environment/sky1_north.png");
    private static final ResourceLocation SOUTH = new ResourceLocation("lunarnether:environment/sky1_south.png");
    private static final ResourceLocation EAST = new ResourceLocation("lunarnether:environment/sky1_east.png");
    private static final ResourceLocation WEST = new ResourceLocation("lunarnether:environment/sky1_west.png");
    private static final ResourceLocation UP = new ResourceLocation("lunarnether:environment/sky1_up.png");
    private static final ResourceLocation DOWN = new ResourceLocation("lunarnether:environment/sky1_down.png");

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {

        if (mc.player == null || world.provider.getDimension() != -1) {
            return;
        }


        if (mc.player.posY > 127.0) {
            renderCustomSkybox(partialTicks, world, mc);
        }
    }
    public float getCurrentLightLevel(WorldClient world) {

        long worldTime = world.getWorldTime();
        float dayProgress = (float)(worldTime % 24000L) / 24000.0F;


        float rotationAngle = dayProgress * 360.0F;


        float lightLevel;
        if (rotationAngle <= 180.0F) {

            lightLevel = rotationAngle / 180.0F;
        } else {

            lightLevel = (360.0F - rotationAngle) / 180.0F;
        }

        return lightLevel;
    }
    private void renderCustomSkybox(float partialTicks, WorldClient world, Minecraft mc) {

        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.depthMask(false);


        GlStateManager.disableDepth();

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuffer();


        float size = 100.0F;


        float rotationAngle = LunarTime.now(world, partialTicks) * 360.0F;


        float lightLevel;
        if (rotationAngle <= 180.0F) {

            lightLevel = rotationAngle / 180.0F;
        } else {

            lightLevel = (360.0F - rotationAngle) / 180.0F;
        }


        float ambientLight = 0.5F + (lightLevel * 1.0F);
        GlStateManager.color(ambientLight, ambientLight, ambientLight, 1.0F);


        GlStateManager.pushMatrix();


        GlStateManager.rotate(rotationAngle, 1.0F, 0.0F, 0.0F);


        for (int i = 0; i < 6; ++i) {
            GlStateManager.pushMatrix();


            switch (i) {
                case 0:
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(NORTH);
                    break;
                case 1:
                    GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(SOUTH);
                    break;
                case 2:
                    GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(UP);
                    break;
                case 3:
                    GlStateManager.rotate(0.0F, 1.0F, 0.0F, 0.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(DOWN);
                    break;
                case 4:
                    GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(EAST);
                    break;
                case 5:
                    GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(WEST);
                    break;
            }


            bufferbuilder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            bufferbuilder.pos(-size, -size, -size).tex(0.0D, 0.0D).endVertex();
            bufferbuilder.pos(-size, -size, size).tex(0.0D, 1.0D).endVertex();
            bufferbuilder.pos(size, -size, size).tex(1.0D, 1.0D).endVertex();
            bufferbuilder.pos(size, -size, -size).tex(1.0D, 0.0D).endVertex();
            tessellator.draw();

            GlStateManager.popMatrix();
        }


        GlStateManager.popMatrix();


        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();


        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}

