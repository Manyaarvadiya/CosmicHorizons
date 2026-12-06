package net.distant.cosmos.core.physics.charge;

import net.minecraft.util.Mth;

final class EulerMath {

    // when cos(pitch) is ~0 yaw and roll cant be told apart (gimbal lock), then we fold it all into yaw
    private static final double GIMBAL_EPSILON = 1e-6;

    private EulerMath() {}

    // same order the model rotation is applied in on the render side (y, x, z, with y and z negated)
    static double[][] modelRotation(float rotXDegrees, float rotYDegrees, float rotZDegrees) {
        return multiply(multiply(aroundY(-rotYDegrees), aroundX(rotXDegrees)), aroundZ(-rotZDegrees));
    }

    static double[][] aroundX(double degrees) {
        double radians = Math.toRadians(degrees);
        double cosA = Math.cos(radians);
        double sinA = Math.sin(radians);
        return new double[][]{{1, 0, 0}, {0, cosA, -sinA}, {0, sinA, cosA}};
    }

    static double[][] aroundY(double degrees) {
        double radians = Math.toRadians(degrees);
        double cosA = Math.cos(radians);
        double sinA = Math.sin(radians);
        return new double[][]{{cosA, 0, sinA}, {0, 1, 0}, {-sinA, 0, cosA}};
    }


    static double[][] aroundZ(double degrees) {
        double radians = Math.toRadians(degrees);
        double cosA = Math.cos(radians);
        double sinA = Math.sin(radians);
        return new double[][]{{cosA, -sinA, 0}, {sinA, cosA, 0}, {0, 0, 1}};
    }

    static double[][] multiply(double[][] left, double[][] right) {
        double[][] product = new double[3][3];

        for (int rowIndex = 0; rowIndex < 3; rowIndex++) {
            for (int columnIndex = 0; columnIndex < 3; columnIndex++) {
                double rowTimesColumnSum = 0;
                for (int k = 0; k < 3; k++) rowTimesColumnSum += left[rowIndex][k] * right[k][columnIndex];
                product[rowIndex][columnIndex] = rowTimesColumnSum;
            }
        }

        return product;
    }

    // rotation matrix back to euler angles in y x z order. signs flipped at the end to match the renderer
    static float[] toYxzAngles(double[][] rotationMatrix) {
        double sinX = Mth.clamp(-rotationMatrix[1][2], -1.0, 1.0);
        double rotXDegrees = Math.toDegrees(Math.asin(sinX));
        double cosX = Math.cos(Math.toRadians(rotXDegrees));
        double yawDegrees;
        double rollDegrees;
        if (Math.abs(cosX) > GIMBAL_EPSILON) {
            yawDegrees = Math.toDegrees(Math.atan2(rotationMatrix[0][2], rotationMatrix[2][2]));
            rollDegrees = Math.toDegrees(Math.atan2(rotationMatrix[1][0], rotationMatrix[1][1]));
        }else{
            yawDegrees = Math.toDegrees(Math.atan2(-rotationMatrix[2][0], rotationMatrix[0][0]));
            rollDegrees = 0.0;
        }

        return new float[]{(float) rotXDegrees, (float) -yawDegrees, (float) -rollDegrees};
    }
}
