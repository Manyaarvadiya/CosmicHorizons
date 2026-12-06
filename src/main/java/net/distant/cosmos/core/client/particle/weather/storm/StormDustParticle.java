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
public class StormDustParticle extends TextureSheetParticle {

    private static final float PEAK_ALPHA = 0.22f;
    private static final float SIZE_MIN = 0.03f;
    private static final float SIZE_RANGE = 0.04f;
    private static final float FADE_IN = 0.15f;
    private static final float FADE_OUT = 0.7f;

    private StormDustParticle(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                              double deltaX, double deltaY, double deltaZ, SpriteSet sprites) {
        super(clientLevel, spawnX, spawnY, spawnZ);
        this.xd = deltaX;
        this.yd = deltaY;
        this.zd = deltaZ;
        this.hasPhysics=false;
        this.gravity = 0f;
        this.friction = 0.985f;
        this.lifetime = 40 + random.nextInt(50);
        this.quadSize = SIZE_MIN + random.nextFloat() * SIZE_RANGE;
        this.roll = random.nextFloat()*(float) (Math.PI * 2.0); // tau not pi
        this.oRoll = roll;
        this.alpha = 0f;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float tickProgress = (float) age / lifetime;
        alpha = tickProgress < FADE_IN ? tickProgress / FADE_IN * PEAK_ALPHA : tickProgress > FADE_OUT ? PEAK_ALPHA * (1f - (tickProgress - FADE_OUT) / (1f - FADE_OUT)) : PEAK_ALPHA;
    }


    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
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
            return new StormDustParticle(clientLevel, spawnX, spawnY, spawnZ, deltaX, deltaY, deltaZ, sprites);
        }
    }
}
