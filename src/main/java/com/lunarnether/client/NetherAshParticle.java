package com.lunarnether.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.world.World;

public class NetherAshParticle extends Particle {

    public NetherAshParticle(World worldIn, double xCoordIn, double yCoordIn, double zCoordIn,
                             double xSpeedIn, double ySpeedIn, double zSpeedIn) {
        super(worldIn, xCoordIn, yCoordIn, zCoordIn, xSpeedIn, ySpeedIn, zSpeedIn);

        this.particleMaxAge = 200;


        this.particleScale = 0.8F;


        this.motionX = xSpeedIn;
        this.motionY = ySpeedIn;
        this.motionZ = zSpeedIn;


        this.motionX += (Math.random() - 0.5) * 0.01;
        this.motionZ += (Math.random() - 0.5) * 0.01;


        this.canCollide = true;


        float grayShade = rand.nextFloat() * 0.2F + 0.6F;
        this.particleRed = grayShade;
        this.particleGreen = grayShade;
        this.particleBlue = grayShade;
    }

    @Override
    public int getFXLayer() {

        return 0;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;


        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
        }


        if (this.particleAge % 10 == 0) {
            this.motionX += (Math.random() - 0.5) * 0.01;
            this.motionZ += (Math.random() - 0.5) * 0.01;
        }


        this.motionY -= 0.001;


        this.move(this.motionX, this.motionY, this.motionZ);


        if (this.onGround) {
            this.motionX *= 0.7;
            this.motionZ *= 0.7;
        }
    }


    @Override
    public boolean shouldDisableDepth() {
        return false;
    }
}
