package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.uniform.SoulUniformMap;

final class RingState {
    Object discTextureUsed;
    Object particleTextureUsed;
    Object particleAlbedoUsed;

    SoulSamplerMap discSamplers;
    SoulSamplerMap particleSamplers;
    SoulUniformMap discUniforms;
    SoulUniformMap particleUniforms;
    long lastNanos;
    double phase;
    // laps without the wrap, the per bucket shear phases are made from this one
    double orbitTurns;
    double driftSeconds;
    float particlePresence= 1.0f;
    RingLodTiers tiers;

    RingLodTiers tiersFor(int particleCount, float cubeSize, float ringHeight, float innerRad, float outerRad, float farReach) {
        if (tiers == null || !tiers.matches(particleCount, cubeSize, ringHeight, innerRad, outerRad, farReach)) {
            tiers = RingLodTiers.plan(particleCount, cubeSize, ringHeight, innerRad, outerRad, farReach);
        }
        return tiers;
    }
}
