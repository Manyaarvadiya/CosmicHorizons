package net.distant.cosmos.core.physics.charge;

import net.distant.cosmos.core.physics.BallPhysics;

final class StickOrientation {

    private StickOrientation() {}

    // sets the rotation so the charge lies flat on the surface it hit, with a random spin around the surface normal so they dont all look the same
    // up / down / x faces are simple, the z faces needed the matrix math (applySpunAlignment)
    static void apply(BallPhysics physics, SurfaceFace face) {
        float spin = (float) (Math.random() * 360.0);

        switch (face) {
            case DOWN -> physics.setRotation(0f, spin, 0f);
            case UP -> physics.setRotation(180f, spin, 0f);
            case POS_X -> physics.setRotation(spin, 0f, -90f);
            case NEG_X -> physics.setRotation(spin, 0f, 90f);
            case POS_Z -> applySpunAlignment(physics, -90f, 0f, 0f, spin);
            case NEG_Z -> applySpunAlignment(physics, 90f, 0f, 0f, spin);
        }
    }

    // align to the face first, then roll around y, then turn the matrix back into the 3 angles the renderer wants
    private static void applySpunAlignment(BallPhysics physics,float alignX, float alignY, float alignZ, float spin){
        double[][] alignment = EulerMath.modelRotation(alignX, alignY, alignZ);
        double[][] spinRoll = EulerMath.aroundY(spin);
        float[] eulerAngles = EulerMath.toYxzAngles(EulerMath.multiply(alignment, spinRoll));

        physics.setRotation(eulerAngles[0],eulerAngles[1], eulerAngles[2]);
    }
}
