package net.distant.cosmos.core.client.particle.provider;

import net.distant.cosmos.core.client.particle.RedstoneFallParticle;
import net.distant.cosmos.core.client.particle.ShimmerParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class RedstoneFallParticleProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;

    public RedstoneFallParticleProvider(SpriteSet pSprites) {
        this.sprites = pSprites;
    }

    @Override
    public Particle createParticle(SimpleParticleType pType, ClientLevel pLevel, double xValue, double yValue, double zValue, double velocityX, double velocityY, double velocityZ) {
        return new RedstoneFallParticle(pLevel, xValue, yValue, zValue, velocityX, velocityY, velocityZ, sprites);
    }
}
