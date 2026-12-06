package net.distant.cosmos.core.client.particle.provider;

import net.distant.cosmos.core.client.particle.weather.storm.DustStormParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class DustStormParticleProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;

    public DustStormParticleProvider(SpriteSet pSprites) {
        this.sprites = pSprites;
    }

    @Override
    public Particle createParticle(SimpleParticleType particleType, ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ, double startVelocityX, double startVelocityY, double startVelocityZ) {
        return new DustStormParticle(clientLevel, spawnX, spawnY, spawnZ, startVelocityX, startVelocityY, startVelocityZ, sprites);
    }
}