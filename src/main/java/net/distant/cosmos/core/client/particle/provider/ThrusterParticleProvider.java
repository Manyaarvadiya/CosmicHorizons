package net.distant.cosmos.core.client.particle.provider;

import net.distant.cosmos.core.client.particle.suit.ThrusterParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class ThrusterParticleProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;

    public ThrusterParticleProvider(SpriteSet sprites){
        this.sprites = sprites;
    }

    @Nullable
    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel clientLevel, double xValue, double yValue, double zValue,
                                   double velocityX, double velocityY, double velocityZ) {
        return new ThrusterParticle(clientLevel, xValue, yValue, zValue, velocityX, velocityY, velocityZ, this.sprites);
    }
}
