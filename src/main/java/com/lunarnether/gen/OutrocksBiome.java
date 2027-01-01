package com.lunarnether.gen;

import git.jbredwards.nether_api.api.audio.IDarkSoundAmbience;
import git.jbredwards.nether_api.api.audio.ISoundAmbience;
import git.jbredwards.nether_api.api.biome.IAmbienceBiome;
import net.minecraft.client.particle.IParticleFactory;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;


public class OutrocksBiome extends Biome implements IAmbienceBiome {
    public OutrocksBiome() {
        super(new BiomeProperties("Outrocks")
                .setTemperature(0.9F)
                .setRainfall(0.9F)
                .setBaseHeight(0.1F)
                .setHeightVariation(0.2F)
                .setRainDisabled());
        this.setRegistryName("lunarnether", "outrocks");

        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
    }

    @Override
    @Nullable
    public SoundEvent getAmbientSound() {


        return null;
    }

    @Override
    @Nullable
    public ISoundAmbience getRandomAmbientSound() {
        return null;
    }

    @Override
    @Nullable
    public IDarkSoundAmbience getDarkAmbienceSound() {
        return null;
    }

    @Override
    public IParticleFactory[] getAmbientParticles() {
        return new IParticleFactory[0];
    }
}

