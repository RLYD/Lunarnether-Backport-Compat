package com.lunarnether.client;

import com.lunarnether.gen.LunarHeight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = "lunarnether")
public class NetherAshRainRenderer {

    private static final int PARTICLE_SPAWN_RATE = 2;
    private static int tickCount = 0;

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;


        if (world.provider.getDimension() == -1) {
            Minecraft mc = Minecraft.getMinecraft();


            if (mc.player == null)
                return;


            tickCount++;
            if (tickCount < PARTICLE_SPAWN_RATE) {
                return;
            }
            tickCount = 0;

            ParticleManager particleManager = mc.effectRenderer;


            if (LunarHeight.isLunarPos(world, mc.player.posX, mc.player.posY, mc.player.posZ)) {

                for (int i = 0; i < 5; i++) {
                    double x = mc.player.posX + (Math.random() - 0.5) * 20.0;
                    double y = mc.player.posY + Math.random() * 15.0;
                    double z = mc.player.posZ + (Math.random() - 0.5) * 20.0;


                    particleManager.addEffect(new NetherAshParticle(world, x, y, z, 0.0, -0.05, 0.0));
                }
            }
        }
    }
}

