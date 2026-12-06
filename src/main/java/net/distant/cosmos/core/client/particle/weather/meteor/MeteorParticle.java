package net.distant.cosmos.core.client.particle.weather.meteor;

import static net.distant.cosmos.core.weather.WeatherMath.TAU_F;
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

// now contains the hot ones too so its a single particle insted of two differnt
@OnlyIn(Dist.CLIENT)
public class MeteorParticle extends TextureSheetParticle {


    private static final int FULL_BRIGHT = 15728880;

    private final Kind particleKind;
    private final float baseSize;

    private MeteorParticle(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                           double deltaX, double deltaY, double deltaZ, SpriteSet sprites, Kind kind) {
        super(clientLevel, spawnX, spawnY, spawnZ);
        this.particleKind = kind;
        this.xd = deltaX;
        this.yd = deltaY;
        this.zd = deltaZ;
        this.hasPhysics = false;
        this.friction = kind.friction;
        this.lifetime = kind.minLife + random.nextInt(kind.lifeSpread);
        this.baseSize = kind.minSize + random.nextFloat() * kind.sizeSpread;
        this.quadSize = baseSize;
        this.roll = random.nextFloat() * TAU_F;
        this.oRoll = roll;
        float shadeFactor = 0.2f + random.nextFloat() * 0.15f;
        if (kind == Kind.SMOKE) setColor(shadeFactor, shadeFactor, shadeFactor);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }

        move(xd, yd, zd);
        xd *= friction;
        yd= yd * friction + particleKind.lift;
        zd *= friction;
        roll += particleKind == Kind.SMOKE ? 0.008f :0.02f;

        float tickProgress = (float) age / lifetime;
        switch (particleKind) {
            case FIRE -> {
                quadSize = baseSize * (1.0f -tickProgress * 0.6f);
                alpha = 1.0f - tickProgress * tickProgress;
                setColor(1.0f,  0.62f - 0.45f * tickProgress, 0.12f * (1.0f - tickProgress));
            }
            // can just reuse for the collision as well
            case EMBER -> {
                float cool = Math.min(1.0f, tickProgress / 0.7f);
                quadSize = baseSize * (1.0f - tickProgress * 0.35f);
                alpha = tickProgress < 0.75f ?0.9f : 0.9f * (1.0f - (tickProgress - 0.75f) / 0.25f);
                setColor(
                        1.0f - 0.75f * cool,
                        0.75f - 0.65f*cool,
                        0.25f - 0.2f * cool);
            }
            default -> {
                quadSize = baseSize * (0.55f + tickProgress * 0.9f);
                alpha = tickProgress < 0.12f ? tickProgress / 0.12f * 0.75f : 0.75f * (1.0f - (tickProgress - 0.12f) / 0.88f);
            }
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        if (particleKind == Kind.FIRE) return FULL_BRIGHT;
        if (particleKind == Kind.EMBER && age < lifetime * 0.55f) return FULL_BRIGHT;
        return super.getLightColor(partialTick);
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;
        private final Kind particleKind;

        public Provider(SpriteSet sprites, Kind kind) {
            this.sprites = sprites;
            this.particleKind = kind;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                                       double deltaX, double deltaY, double deltaZ) {
            return new MeteorParticle(clientLevel, spawnX, spawnY, spawnZ, deltaX, deltaY, deltaZ, sprites, particleKind);
        }
    }

    public enum Kind {
        // now this is part of this class itself and put the sizespread here as well
        SMOKE(0.96f, 0.003, 260, 160, 3.6f, 2.4f),
        FIRE(0.88f, 0.002, 12, 8, 2.6f, 1.4f),
        EMBER(0.9f, 0.003, 40, 30, 2.2f, 1.6f);

        private final float friction;
        private final double lift;
        private final int minLife;
        private final int lifeSpread;
        private final float minSize;
        private final float sizeSpread;

        Kind(float friction, double lift, int minLife, int lifeSpread, float minSize, float sizeSpread) {
            this.friction = friction;
            this.lift = lift;
            this.minLife = minLife;
            this.lifeSpread = lifeSpread;
            this.minSize = minSize;
            this.sizeSpread = sizeSpread;
        }
    }
}
