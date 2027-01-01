package com.lunarnether.client;

import com.lunarnether.gen.LunarHeight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;


@Mod.EventBusSubscriber
public class LunarMusicHandler {
    public static final ResourceLocation MUSIC_ID = new ResourceLocation("lunarnether", "music.basalt_deltas");
    public static SoundEvent MUSIC_EVENT;

    private static final int MIN_DELAY = 12000;
    private static final int MAX_DELAY = 24000;
    private static final float VOLUME = 0.7F;

    private static final Random RAND = new Random();
    private static ISound currentMusic = null;
    private static int tickCounter = 0;
    private static int nextDelay = -1;
    private static boolean wasInLunar = false;

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        MUSIC_EVENT = new SoundEvent(MUSIC_ID).setRegistryName(MUSIC_ID);
        event.getRegistry().register(MUSIC_EVENT);
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null) {
            stopMusic();
            resetDelay();
            wasInLunar = false;
            return;
        }
        boolean inLunar = LunarHeight.isLunarPos(player.world, player.posX, player.posY, player.posZ);
        if (inLunar && !wasInLunar) {

            currentMusic = null;
            resetDelay();
        }
        wasInLunar = inLunar;

        if (currentMusic != null && !mc.getSoundHandler().isSoundPlaying(currentMusic)) {
            currentMusic = null;
            resetDelay();
        }
        if (!inLunar) {
            if (currentMusic != null) {
                stopMusic();
            }
            resetDelay();
            return;
        }
        if (currentMusic != null) {
            return;
        }
        if (nextDelay < 0) {
            nextDelay = MIN_DELAY + RAND.nextInt(MAX_DELAY - MIN_DELAY + 1);
        }
        if (++tickCounter >= nextDelay) {
            tickCounter = 0;
            nextDelay = MIN_DELAY + RAND.nextInt(MAX_DELAY - MIN_DELAY + 1);
            playMusic(mc);
        }
    }

    private static void resetDelay() {
        tickCounter = 0;
        nextDelay = -1;
    }

    @SideOnly(Side.CLIENT)
    private static void playMusic(Minecraft mc) {
        if (MUSIC_EVENT == null) {
            return;
        }


        currentMusic = new PositionedSoundRecord(MUSIC_EVENT.getSoundName(), SoundCategory.MUSIC,
                VOLUME, 1.0F, false, 0, ISound.AttenuationType.NONE, 0.0F, 0.0F, 0.0F);
        mc.getSoundHandler().playSound(currentMusic);
    }

    @SideOnly(Side.CLIENT)
    private static void stopMusic() {
        if (currentMusic != null) {
            Minecraft.getMinecraft().getSoundHandler().stopSound(currentMusic);
            currentMusic = null;
        }
    }
}

