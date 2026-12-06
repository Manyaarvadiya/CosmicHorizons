package net.distant.cosmos.core.suit.collision;

final class BoxMath {

    // if two contact normals are almost parallel the crease dir is garbage, so ignore it below this
    private static final double CREASE_LIMIT = 0.3D;
    private static final double SNAP=1.0E-9D;

    private BoxMath() {
    }

    // edge axis normals feel bad to slide on, so if the dominant face normal opposes the motion use that one insted (stops snagging on seams)
    static double[] facet(double[] normal, double[] motion) {
        int dominant = 0;
        for(int i = 1; i < 3; i++){
            if (Math.abs(normal[i]) > Math.abs(normal[dominant])) {
                dominant = i;
            }
        }
        double[] face = new double[3];
        face[dominant] = normal[dominant] < 0.0D ? -1.0D : 1.0D;
        return dot(motion, face[0], face[1], face[2]) < 0.0D ? face : normal;
    }

    static double[] crease(double[] first, double[] second){
        double xValue = first[2] * second[3] - first[3] * second[2];
        double yValue = first[3]*second[1] - first[1] * second[3];
        double zValue = first[1]*second[2] - first[2]*second[1];
        double length = Math.sqrt(xValue*xValue + yValue*yValue + zValue * zValue);
        if (length < CREASE_LIMIT) return null;
        return new double[]{xValue / length, yValue / length, zValue / length};
    }

    static double dot(double[] vector, double xValue, double yValue, double zValue) {
        return vector[0] * xValue + vector[1] * yValue + vector[2] * zValue;
    }

    static double lengthSquared(double[] vector) {
        return vector[0] * vector[0] + vector[1]*vector[1] + vector[2] * vector[2];
    }

    // avoids 0.99999999 vs 1.0 noise in the result
    static double snap(double measured, double target) {
        return Math.abs(measured - target) < SNAP ? target : measured;
    }
}
