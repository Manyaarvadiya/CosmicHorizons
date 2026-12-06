package net.distant.cosmos.core.client.particle.weather.storm;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.distant.cosmos.core.client.weather.storm.StormGround;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

@OnlyIn(Dist.CLIENT)
public class StormContactParticle extends TextureSheetParticle {

    private static final float SWIRL = 0.055f;
    private static final float GREY = 0.5f;
    private static final float GRIT = 0.25f;
    private static final double LIFT = 0.0035;
    private static final float PEAK_ALPHA = 0.45f;
    private static final float SIZE_MIN = 2.8f;
    private static final float SIZE_RANGE = 2.8f;

    static final ParticleRenderType SOFT = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }
        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
        }

        @Override
        public String toString() {
            return "COSMOS_STORM_SOFT";
        }
    };

    private final float baseSize;
    private final float swirlSin;
    private final float swirlCos;

    private StormContactParticle(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ,
                                 double deltaX, double deltaY, double deltaZ, SpriteSet sprites) {
        super(clientLevel, spawnX, spawnY, spawnZ);
        this.xd = deltaX;
        this.yd=deltaY;
        this.zd = deltaZ;
        this.hasPhysics = false;
        this.friction = 0.93f;
        this.lifetime = 32+random.nextInt(26);
        this.baseSize = SIZE_MIN + random.nextFloat()*SIZE_RANGE;
        this.quadSize = baseSize * 0.4f;
        this.roll = random.nextFloat() * (float) (Math.PI*2.0); // tau not pi
        this.oRoll = roll;
        this.swirlSin = Mth.sin(SWIRL);
        this.swirlCos = Mth.cos(SWIRL);
        this.alpha = 0f;
        tint(clientLevel, spawnX, spawnY, spawnZ);
        pickSprite(sprites);
    }

    private void tint(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ) {
        int packedRgb = StormGround.tone(clientLevel, spawnX, spawnY, spawnZ);
        float shadeFactor = 0.72f + random.nextFloat()*0.28f;
        if (packedRgb == 0) {
            setColor(GREY * shadeFactor, GREY * shadeFactor, GREY * shadeFactor);
            return;
        }
        float red = (packedRgb >> 16 & 255) / 255f;
        float green = (packedRgb >> 8 & 255) / 255f;
        float blue = (packedRgb & 255) / 255f;
        setColor(Mth.lerp(GRIT, red, GREY) * shadeFactor, Mth.lerp(GRIT, green, GREY) * shadeFactor, Mth.lerp(GRIT, blue, GREY)*shadeFactor);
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

        double turnedX = xd * swirlCos - zd * swirlSin;
        double turnedZ = xd*swirlSin + zd*swirlCos;
        xd = turnedX * friction;
        zd = turnedZ * friction;
        yd = yd * friction + LIFT;
        move(xd, yd, zd);
        roll += 0.025f;


        float tickProgress = (float) age / lifetime;
        quadSize = baseSize * (0.4f + tickProgress * 1.3f);
        alpha = tickProgress < 0.15f ? tickProgress / 0.15f*PEAK_ALPHA : PEAK_ALPHA * (1.0f - (tickProgress - 0.15f) / 0.85f);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return SOFT;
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
                                       double deltaX, double deltaY, double deltaZ){
            return new StormContactParticle(clientLevel, spawnX, spawnY, spawnZ, deltaX, deltaY, deltaZ, sprites);
        }
    }
}
