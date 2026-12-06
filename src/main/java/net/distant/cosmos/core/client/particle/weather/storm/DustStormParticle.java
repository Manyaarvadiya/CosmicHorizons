package net.distant.cosmos.core.client.particle.weather.storm;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public class DustStormParticle extends TextureSheetParticle {

    private final SpriteSet sprites;

    public DustStormParticle(ClientLevel clientLevel, double spawnX, double spawnY, double spawnZ, double startVelocityX, double startVelocityY, double startVelocityZ, SpriteSet spriteSet) {
        super(clientLevel, spawnX, spawnY, spawnZ, startVelocityX, startVelocityY, startVelocityZ);
        this.sprites = spriteSet;

        this.friction = 0.96F;
        this.gravity = 0.0F;
        this.xd = startVelocityX;
        this.yd = startVelocityY + 0.05D;
        this.zd = startVelocityZ;

        this.lifetime = 60 + this.random.nextInt(20);

        float scale = 2.0F + this.random.nextFloat()*1.0F; //this has randomness too
        //float scale = 2.0F + this.random.nextFloat() * 2.0F;
        //float scale = 1.0F + this.random.nextFloat() * 2.5F;
        this.quadSize = scale;

        this.setColor(0.72F, 0.55F, 0.35F);
        this.setAlpha(1.0F);

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick(){
        super.tick();

        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public float getQuadSize(float pSclFac) {
        return this.quadSize;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
}