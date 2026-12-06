package net.distant.cosmos.core.physics.grenade;

final class BlackholeRadius {

    private BlackholeRadius() {}

    // 3 radii, all from the scale: visual = what you see, horizon = where blocks die (the middle quarter), orbit = where orbiting blocks circle
    static double visual(float scale) {
        return scale * GrenadeSettings.BLACKHOLE_RADIUS_PER_SCALE;
    }

    // never smaller than BLOCK_DISCARD_RADIUS so it works at tiny scales too
    static double horizon(float scale) {
        return Math.max(GrenadeSettings.BLOCK_DISCARD_RADIUS,visual(scale)*GrenadeSettings.HORIZON_FRACTION);
    }

    // allways at least ORBIT_MIN_GAP outside the horizon
    static double orbit(float scale) {
        return Math.max(visual(scale) * GrenadeSettings.ORBIT_RADIUS_FACTOR,horizon(scale) + GrenadeSettings.ORBIT_MIN_GAP);
    }
}