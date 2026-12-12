package com.venommod.venom.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.world.World;

/** Black (or occasionally white) organic wisp that rises and thins out. */
public class ParticleSymbiote extends Particle {
    public ParticleSymbiote(World world, double x, double y, double z,
                            double mx, double my, double mz, boolean white) {
        super(world, x, y, z, mx, my, mz);
        if (white) {
            particleRed = 0.92F; particleGreen = 0.92F; particleBlue = 0.94F;
        } else {
            particleRed = 0.04F; particleGreen = 0.04F; particleBlue = 0.05F;
        }
        particleAlpha = 0.9F;
        particleScale = 0.8F + rand.nextFloat() * 0.5F;
        particleMaxAge = 20 + rand.nextInt(14);
        setParticleTextureIndex(7);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        motionY += 0.004D;
        setParticleTextureIndex(7 - particleAge * 8 / particleMaxAge);
    }
}
