package net.distant.cosmos.api.universe.light.engine;

// a light ray as main axis (marchAxis), step direction on it and the sideways drift per step
// all done once per direction so the loops only look stuff up
public final class RayGeometry {

    private final float rayDirectionX;
    private final float rayDirectionY;
    private final float rayDirectionZ;

    private final MarchAxis marchAxis;
    private final int stepDirection;
    private final double slopeP;
    private final double slopeQ;

    private final SectionOffsets upstream;
    private final SectionOffsets downstream;

    public RayGeometry(float rawDirectionX, float rawDirectionY, float rawDirectionZ) {
        float rawLength = (float)Math.sqrt(rawDirectionX * rawDirectionX + rawDirectionY * rawDirectionY + rawDirectionZ*rawDirectionZ);
        // zero-ish direction would divide by nothing, just point straight up
        if(rawLength < 1.0E-6F) {
            rawDirectionX = 0.0F;
            rawDirectionY = 1.0F;
            rawDirectionZ = 0.0F;
            rawLength = 1.0F;
        }

        rayDirectionX = rawDirectionX / rawLength;
        rayDirectionY = rawDirectionY / rawLength;
        rayDirectionZ = rawDirectionZ / rawLength;

        marchAxis = MarchAxis.dominant(rayDirectionX, rayDirectionY, rayDirectionZ);
        float mainComponent = component(marchAxis.axisIndex);

        stepDirection = mainComponent >= 0 ? 1 : -1;

        // how far the ray drifts sideways per block moved along the main axis
        slopeP = (double) component(marchAxis.lateralP) / mainComponent;
        slopeQ = (double) component(marchAxis.lateralQ) / mainComponent;

        int signAlongP = sign(slopeP*stepDirection);
        int signAlongQ = sign(slopeQ * stepDirection);

        upstream = SectionOffsets.of(stepDirection, signAlongP,signAlongQ);
        downstream = SectionOffsets.of(-stepDirection, -signAlongP, -signAlongQ);
    }


    private static int sign(double component){
        return component > 0 ? 1 : (component < 0 ? -1 : 0);
    }

    // stepping idea came from reading about line drawing (bresenham-ish), then i bent it to 3d.
    // rounds along * slope to nearest int (floor of +0.5) i know there is a better solution but ive already ran out of motivation on this
    private static int lattice(int alongAxis, double sidewaysSlope) {
        return (int) Math.floor(alongAxis * sidewaysSlope + 0.5);
    }

    private float component(int rayStepIndex) {
        return rayStepIndex == 0 ? rayDirectionX : rayStepIndex == 1 ? rayDirectionY : rayDirectionZ;
    }

    public float rayDirectionX(){
        return rayDirectionX;
    }
    public float rayDirectionY(){
        return rayDirectionY;
    }
    public float rayDirectionZ(){
        return rayDirectionZ;
    }

    public MarchAxis marchAxis() {
        return marchAxis;
    }

    public int stepDirection(){
        return stepDirection;
    }

    // sideways jump you get when stepping from along to along + step
    public int shiftP(int alongAxis) {
        return lattice(alongAxis + stepDirection, slopeP) - lattice(alongAxis, slopeP);
    }

    public int shiftQ(int alongAxis) {
        return lattice(alongAxis + stepDirection, slopeQ) - lattice(alongAxis, slopeQ);
    }

    SectionOffsets upstream() {
        return upstream;
    }

    SectionOffsets downstream() {
        return downstream;
    }
}
