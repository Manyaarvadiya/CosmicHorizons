package net.distant.cosmos.core.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;


public class RedstoneFallParticle extends TextureSheetParticle {

    private final SpriteSet sprites;

    public RedstoneFallParticle(ClientLevel pLevel, double pPosX, double pPosY, double pPosZ, double pDX, double pDY, double pDZ, SpriteSet pSprites) {
        super(pLevel, pPosX, pPosY, pPosZ, pDX, pDY, pDZ);

        this.sprites = pSprites;

        this.friction = 0.5F;
        this.gravity = 0.5F;

        this.lifetime = 60;

        this.setSize(0.2F, 0.2F);


        this.pickSprite(pSprites);
    }

    @Override
    public void tick() {
        super.tick();

        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public ParticleRenderType getRenderType(){
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
