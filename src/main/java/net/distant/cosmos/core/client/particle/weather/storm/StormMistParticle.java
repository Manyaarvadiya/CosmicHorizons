package net.distant.cosmos.core.client.particle.weather.storm;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

@OnlyIn(Dist.CLIENT)
public class StormMistParticle extends TextureSheetParticle {

    private static final float PEAK_ALPHA = 0.16f;
    private static final float SIZE_MIN = 4f;
    private static final float SIZE_RANGE = 5f;
    private static final float FADE_IN = 0.25f;

    private final float baseSize;
    private final float spinSpeed;

    private StormMistParticle(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                              double deltaX, double deltaY, double deltaZ, SpriteSet sprites) {
        super(clientLevel, spawnX, spawnY, spawnZ);
        this.xd = deltaX;
        this.yd = deltaY;
        this.zd = deltaZ;
        this.hasPhysics = false;
        this.gravity = 0f;
        this.friction = 0.99f;
        this.lifetime = 90 + random.nextInt(60);
        this.baseSize = SIZE_MIN + random.nextFloat() * SIZE_RANGE;
        this.quadSize = baseSize;
        this.roll = random.nextFloat() * (float) (Math.PI * 2.0); // tau not pi
        this.oRoll = roll;
        this.spinSpeed = (random.nextFloat() - 0.5f) * 0.01f;
        this.alpha = 0f;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += spinSpeed;
        float tickProgress = (float) age / lifetime;
        quadSize = baseSize * (0.8f + tickProgress*0.6f);
        alpha = tickProgress < FADE_IN ? tickProgress / FADE_IN * PEAK_ALPHA : PEAK_ALPHA * (1f - (tickProgress - FADE_IN) / (1f - FADE_IN));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return StormContactParticle.SOFT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                                       double deltaX, double deltaY, double deltaZ) {
            return new StormMistParticle(clientLevel, spawnX, spawnY, spawnZ, deltaX, deltaY, deltaZ, sprites);
        }
    }
}
