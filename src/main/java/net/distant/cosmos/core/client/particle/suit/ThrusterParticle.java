package net.distant.cosmos.core.client.particle.suit;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;

public class ThrusterParticle extends TextureSheetParticle {
    private static final float BASE_SIZE = 0.078F;

    private static final float START_SCALE=0.7F;
    private static final float GROWTH = 1.5F;
    private static final float PEAK_ALPHA = 0.6F;
    private static final float RISE = 0.18F;
    private static final float SPIN = 0.12F;
    private static final float NEAR_HIDDEN = 0.25F;
    private static final float NEAR_VISIBLE = 0.8F;

    private static final int FULL_BRIGHT = 0xF000F0;

    private static final ParticleRenderType NO_DEPTH_WRITE = new ParticleRenderType(){
        @Override
        public void begin(BufferBuilder builder, net.minecraft.client.renderer.texture.TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.enableDepthTest();

            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "cosmos:thruster_no_depth_write";
        }
    };
    private final SpriteSet sprites;
    private final float spinSpeed;

    public ThrusterParticle(ClientLevel currentClientLevel, double xValue, double yValue, double zValue,
                            double velocityX, double velocityY, double velocityZ, SpriteSet sprites) {
        super(currentClientLevel, xValue, yValue, zValue);
        this.sprites = sprites;
        this.xd = velocityX;
        this.yd = velocityY;

        this.zd = velocityZ;
        this.friction=0.6F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 6 + this.random.nextInt(4);

        this.quadSize = BASE_SIZE*(0.8F + this.random.nextFloat() * 0.4F);
        this.alpha=0.0F;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.spinSpeed = (this.random.nextFloat() - 0.5F) * SPIN;

        this.setColor(0.92F, 0.96F, 1.0F);
        this.setSpriteFromAge(sprites);
    }
    @Override
    public void tick(){
        super.tick();
        if(this.removed) return;

        float life = (float) this.age / (float) this.lifetime;
        float rise = Mth.clamp(life / RISE, 0.0F, 1.0F);
        float fall = 1.0F-life;
        this.alpha = PEAK_ALPHA * rise*rise * (3.0F - 2.0F * rise) * fall * fall;
        this.oRoll = this.roll;

        this.roll += this.spinSpeed;
        this.rCol = Mth.lerp(life, 0.92F, 0.6F);
        this.gCol = Mth.lerp(life, 0.96F, 0.75F);
        this.setSpriteFromAge(this.sprites);
    }
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        double deltaX = Mth.lerp(partialTick, this.xo, this.x) - camera.getPosition().x;

        double deltaY=Mth.lerp(partialTick, this.yo, this.y) - camera.getPosition().y;
        double deltaZ = Mth.lerp(partialTick, this.zo, this.z) - camera.getPosition().z;
        float distance = (float) Math.sqrt(deltaX*deltaX + deltaY * deltaY + deltaZ * deltaZ);
        float fade = Mth.clamp((distance - NEAR_HIDDEN) / (NEAR_VISIBLE - NEAR_HIDDEN), 0.0F, 1.0F);
        if (fade <= 0.0F) return;
        float alpha = this.alpha;
        this.alpha = alpha * fade;

        super.render(buffer, camera, partialTick);
        this.alpha = alpha;
    }
    @Override
    public float getQuadSize(float partialTick) {
        float life = ((float) this.age + partialTick) / (float) this.lifetime;
        return this.quadSize * (START_SCALE + life * GROWTH);
    }
    @Override
    protected int getLightColor(float partialTick){
        return FULL_BRIGHT;
    }
    @Override
    public ParticleRenderType getRenderType() {
        return NO_DEPTH_WRITE;
    }
}
