package net.distant.cosmos.core.physics.charge;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

final class ChargeBlast {

    // 4.25 is a bit more than tnt (4). explode() with TNT interaction so it breaks blocks like tnt does
    private static final float POWER=4.25f;
    private static final int SHOCKWAVE_PARTICLES = 20;

    private ChargeBlast() {}

    static void detonate(Level chargeBlastLevel, double blastX, double blastY, double blastZ) {
        chargeBlastLevel.explode(null, blastX, blastY, blastZ, POWER, false, Level.ExplosionInteraction.TNT);
        spawnBurst(chargeBlastLevel, blastX, blastY, blastZ);
    }

    // purely visual: flash + big explosion + smoke + a ring of sweep particles that fly outward
    private static void spawnBurst(Level chargeBlastLevel, double blastX, double blastY, double blastZ) {
        if (!(chargeBlastLevel instanceof ServerLevel serverLevel)) return;

        serverLevel.sendParticles(ParticleTypes.FLASH, blastX, blastY, blastZ, 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, blastX, blastY, blastZ, 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.sendParticles(ParticleTypes.POOF, blastX, blastY, blastZ, 40, 0.9, 0.9, 0.9, 0.12);
        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, blastX, blastY, blastZ, 24, 0.6, 0.6, 0.6, 0.05);
        serverLevel.sendParticles(ParticleTypes.CRIT, blastX, blastY, blastZ, 30, 1.1, 1.1, 1.1, 0.35);

        for (int i = 0; i < SHOCKWAVE_PARTICLES; i++) {
            double angle = (2 * Math.PI * i) / SHOCKWAVE_PARTICLES;
            double ringX = Math.cos(angle);
            double ringZ = Math.sin(angle);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    blastX + ringX*0.4, blastY + 0.1, blastZ+ringZ * 0.4, 1,
                    ringX * 0.5,0.0, ringZ * 0.5, 0.0);
        }
    }
}
