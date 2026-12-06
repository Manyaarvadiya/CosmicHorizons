package net.distant.cosmos.core.suit.collision;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

// A box with arbitrary orientation, used for ship hulls and the suit body. Overlap and sweep tests use the separating axis theorem
// over 15 candidate axes: 3 box axes, 3 world axes and 9 cross products.
public class OrientedBox {
    // gap left between the box and obstacles so we never end up exactly touching (float issues)
    private static final double SKIN = 1.0E-3D;
    private static final double MAX_PUSH = 0.5D;

    private static final double STATIC_SPEED = 1.0E-12D;

    private static final double PARALLEL_LIMIT = 1.0E-4D;

    private static final double MOTION_EPSILON = 1.0E-14D;

    // edge axes count 1.2x worse than face axes when picking the push dir, so faces win ties
    private static final double EDGE_BIAS = 1.2D;

    private static final int FACE_TESTS = 6;

    // private static final int SLIDE_PASSES = 6;
    private static final int SLIDE_PASSES = 4;

    private static final int PUSH_PASSES = 16;

    private final double[] center = new double[3];
    private final double[][] axes;
    private final double[] half;

    // 3 box axes + 3 world axes + 9 cross products = 15 sat axes
    private final double[][] tests;
    private final double[] radii;
    private int testCount;
    private double sphere;

    public OrientedBox(double xValue, double yValue, double zValue, double[][] axes, double halfX, double halfY, double halfZ){
        this.axes = new double[3][3];
        this.half = new double[3];
        this.tests = new double[15][3];
        this.radii = new double[15];
        this.center[0] = xValue;
        this.center[1]=yValue;

        this.center[2] = zValue;
        this.half[0] = halfX;
        this.half[1] = halfY;
        this.half[2] = halfZ;
        for(int i = 0; i < 3; i++){
            System.arraycopy(axes[i], 0, this.axes[i], 0, 3);
        }
        // radius of the sphere around the center that holds the whole box
        this.sphere = Math.sqrt(halfX * halfX + halfY * halfY + halfZ * halfZ);

        this.buildTests();
    }

    private OrientedBox(OrientedBox source, double deltaX, double deltaY, double deltaZ) {
        this.center[0] = source.center[0] + deltaX;
        this.center[1] = source.center[1] + deltaY;
        this.center[2] = source.center[2] + deltaZ;
        this.axes = source.axes;

        this.half = source.half;
        this.tests = source.tests;
        this.radii = source.radii;
        this.testCount = source.testCount;
        this.sphere = source.sphere;
    }

    public OrientedBox translated(double deltaX, double deltaY, double deltaZ) {
        return new OrientedBox(this, deltaX, deltaY, deltaZ);
    }

    public AABB bounds() {
        double reachX = this.reach(0);
        double reachY = this.reach(1);
        double reachZ = this.reach(2);
        return new AABB(
                this.center[0] - reachX, this.center[1] - reachY, this.center[2] - reachZ,
                this.center[0] + reachX, this.center[1] + reachY, this.center[2] + reachZ);
    }

    public double clip(Vec3 segmentStart, Vec3 segmentEnd, double margin) {
        double[] origin = {segmentStart.x - this.center[0], segmentStart.y - this.center[1], segmentStart.z - this.center[2]};
        double[] delta = {segmentEnd.x - segmentStart.x, segmentEnd.y - segmentStart.y, segmentEnd.z - segmentStart.z};
        double enter = 0.0D;
        double exit = 1.0D;

        for (int i = 0; i < 3; i++) {
            double start = BoxMath.dot(origin, this.axes[i][0], this.axes[i][1], this.axes[i][2]);
            double travel = BoxMath.dot(delta, this.axes[i][0], this.axes[i][1], this.axes[i][2]);
            double extent = this.half[i]+margin;

            // ray is parallel to this slab, either allways inside or never
            if (Math.abs(travel) < 1.0E-12D) {
                if (start < -extent || start > extent) return -1.0D;
                continue;
            }

            double near = (-extent - start) / travel;
            double far = (extent - start) / travel;

            if(near > far) {
                double swap = near;
                near=far;
                far = swap;
            }
            enter = Math.max(enter, near);
            exit = Math.min(exit, far);
            if (enter > exit) return -1.0D;
        }
        return enter;
    }

    public Vec3 slide(List<AABB> obstacles, Vec3 motion){
        return this.slide(obstacles, List.of(), motion);
    }

    // moves the box along the motion and returns the displacement that was possible. After a contact the remaining motion is projected onto the contact surface
    public Vec3 slide(List<AABB> obstacles, List<OrientedBox> others, Vec3 motion){
        double[] offset = new double[3];
        double[] remaining = {motion.x, motion.y, motion.z};
        boolean blocked = false;

        double[] previous = null;

        // sweep, move up to the contact, slide along the normal, repeat. 4 passes is enough for corners (mostly)
        for (int collisionPass = 0; collisionPass < SLIDE_PASSES; collisionPass++) {
            if (BoxMath.lengthSquared(remaining) < MOTION_EPSILON) break;
            double[] contact = null;
            for(AABB obstacle : obstacles) {
                double[] hitResult = this.sweep(obstacle, offset, remaining);

                if (hitResult != null && (contact == null || hitResult[0] < contact[0])) contact = hitResult;
            }
            for(OrientedBox otherHullBox : others) {
                double[] hitResult = this.sweepBox(otherHullBox, offset, remaining);

                if (hitResult != null && (contact == null || hitResult[0] < contact[0])) contact = hitResult;
            }
            if(contact == null){
                for (int i = 0; i < 3; i++) {
                    offset[i] += remaining[i];
                }
                break;
            }
            blocked = true;
            double speed = -BoxMath.dot(remaining, contact[1], contact[2], contact[3]);

            // stop SKIN short of the surface so we dont stick in it
            double advance = speed > 0.0D ? Math.max(0.0D, contact[0] - SKIN / speed) : contact[0];
            double timeLeft=1.0D - advance;

            for(int i = 0; i < 3; i++) {
                offset[i] += remaining[i] * advance;
                remaining[i] *= timeLeft;
            }
            double intoSurface = BoxMath.dot(remaining, contact[1], contact[2], contact[3]);

            if (intoSurface < 0.0D) {
                // two walls in a row: slide along their crease instead of bouncing between them
                double[] crease = previous == null ? null : BoxMath.crease(previous, contact);

                if(crease != null) {
                    double creaseRun = BoxMath.dot(remaining, crease[0], crease[1], crease[2]);
                    remaining[0] = crease[0]*creaseRun;
                    remaining[1] = crease[1] * creaseRun;
                    remaining[2] = crease[2] * creaseRun;
                } else {
                    remaining[0] -= contact[1] * intoSurface;

                    remaining[1] -= contact[2] * intoSurface;
                    remaining[2] -= contact[3] * intoSurface;
                }
            }
            // if sliding would send us backwards compared to the original motion, kill it
            if (BoxMath.dot(remaining, motion.x, motion.y, motion.z) < 0.0D) {
                remaining[0] = 0.0D;

                remaining[1] = 0.0D;
                remaining[2] = 0.0D;
            }
            previous = contact;
        }
        if (!blocked) return motion;
        return new Vec3(
                BoxMath.snap(offset[0], motion.x),
                BoxMath.snap(offset[1], motion.y),
                BoxMath.snap(offset[2], motion.z));
    }

    public Vec3 pushOut(List<AABB> obstacles) {
        return this.pushOut(obstacles, List.of());
    }

    // returns the smallest displacement that separates the box from everything it overlaps, with the total push capped
    public Vec3 pushOut(List<AABB> obstacles, List<OrientedBox> others) {
        double[] push = new double[3];
        for (int collisionPass = 0; collisionPass < PUSH_PASSES; collisionPass++) {
            boolean moved = false;

            for(AABB obstacle : obstacles){
                double[] step = this.separate(obstacle, push);

                if(step == null) continue;
                push[0] += step[0];
                push[1] += step[1];
                push[2] += step[2];
                moved = true;
            }

            for(OrientedBox otherHullBox : others){
                double[] step = this.separateBox(otherHullBox, push);

                if(step == null) continue;
                push[0] += step[0];
                push[1] += step[1];
                push[2] += step[2];
                moved = true;
            }

            if (!moved) break;
        }
        // cap the total push
        double length = Math.sqrt(BoxMath.lengthSquared(push));
        if (length > MAX_PUSH) {
            double scale = MAX_PUSH / length;
            return new Vec3(push[0] * scale, push[1] * scale, push[2] * scale);
        }
        return new Vec3(push[0], push[1], push[2]);
    }

    public boolean overlaps(AABB obstacle){
        return this.separate(obstacle, new double[3]) != null;
    }

    public boolean overlaps(OrientedBox otherHullBox){
        return this.separateBox(otherHullBox, new double[3]) != null;
    }

    public Vec3 center() {
        return new Vec3(this.center[0], this.center[1], this.center[2]);
    }

    public Vec3 axis(int i){
        return new Vec3(this.axes[i][0], this.axes[i][1], this.axes[i][2]);
    }

    public double halfExtent(int i) {
        return this.half[i];
    }

    // sat sweep against an aabb, gives back {time, normal xyz, axis index} or null
    private double[] sweep(AABB obstacle, double[] offset, double[] motion) {
        double relX = (obstacle.minX + obstacle.maxX) * 0.5D - this.center[0] - offset[0];
        double relY = (obstacle.minY + obstacle.maxY) * 0.5D - this.center[1] - offset[1];
        double relZ = (obstacle.minZ + obstacle.maxZ) * 0.5D - this.center[2]-offset[2];

        double obsHalfX = (obstacle.maxX - obstacle.minX) * 0.5D;
        double obsHalfY = (obstacle.maxY - obstacle.minY)*0.5D;
        double obsHalfZ=(obstacle.maxZ - obstacle.minZ)*0.5D;
        double enter = Double.NEGATIVE_INFINITY;
        double exit = Double.POSITIVE_INFINITY;
        int enterAxis = -1;

        double enterSpeed = 0.0D;
        double minDepth = Double.POSITIVE_INFINITY;
        int depthAxis = -1;
        double depthSide = 0.0D;
        for (int i = 0; i < this.testCount; i++) {
            double[] axis = this.tests[i];

            double distance = relX * axis[0] + relY * axis[1] + relZ * axis[2];
            double radius = this.radii[i] + obsHalfX * Math.abs(axis[0]) + obsHalfY * Math.abs(axis[1]) + obsHalfZ * Math.abs(axis[2]);
            double speed = BoxMath.dot(motion, axis[0], axis[1], axis[2]);
            double depth=radius - Math.abs(distance);
            double rank = i < FACE_TESTS ? depth : depth * EDGE_BIAS;

            if (rank < minDepth) {
                minDepth = rank;
                depthAxis = i;
                depthSide = distance;
            }
            if (Math.abs(speed) < STATIC_SPEED) {
                if (depth <= 0.0D) return null;
                continue;
            }

            double first = (distance - radius) / speed;
            double second = (distance + radius) / speed;
            double low = Math.min(first, second);
            double high = Math.max(first, second);

            if(low > enter){
                enter = low;
                enterAxis = i;
                enterSpeed = speed;
            }
            if (high < exit) exit = high;

            if(enter >= exit) return null;
        }
        if (exit <= 0.0D || enter > 1.0D || enterAxis < 0) return null;

        // enter >= 0 means a hit in the future, otherwise were already overlapping and use the shallowest axis
        if(enter >= 0.0D) {
            double[] axis = this.tests[enterAxis];
            double sign = enterSpeed > 0.0D ? -1.0D : 1.0D;
            double[] normal = {axis[0] * sign, axis[1] * sign, axis[2]*sign};

            if (enterAxis >= FACE_TESTS) normal = BoxMath.facet(normal, motion);
            return new double[]{enter, normal[0], normal[1], normal[2], enterAxis};
        }
        double[] axis = this.tests[depthAxis];
        double sign = depthSide > 0.0D ? -1.0D : 1.0D;
        double normalX = axis[0] * sign;

        double normalY = axis[1] * sign;
        double normalZ = axis[2] * sign;

        // overlapping but moving away, let it go
        if (BoxMath.dot(motion, normalX, normalY, normalZ) >= 0.0D) return null;
        return new double[]{0.0D, normalX, normalY, normalZ, depthAxis};
    }

    private double[][] pairAxes(OrientedBox otherHullBox) {
        double[][] found = new double[15][];
        int count = 0;
        for (int i = 0; i < 3; i++) found[count++] = this.axes[i];
        for (int i = 0; i < 3; i++) found[count++] = otherHullBox.axes[i];

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double[] ownAxis = this.axes[i];
                double[] otherAxis = otherHullBox.axes[j];
                double xValue = ownAxis[1] * otherAxis[2] - ownAxis[2] * otherAxis[1];

                double yValue = ownAxis[2] * otherAxis[0] - ownAxis[0] * otherAxis[2];
                double zValue = ownAxis[0] * otherAxis[1] - ownAxis[1] * otherAxis[0];
                double crossLength = Math.sqrt(xValue * xValue + yValue * yValue + zValue * zValue);

                if (crossLength < PARALLEL_LIMIT) continue;
                found[count++] = new double[]{xValue / crossLength, yValue / crossLength, zValue / crossLength};
            }
        }
        double[][] trimmed = new double[count][];

        System.arraycopy(found, 0, trimmed, 0, count);
        return trimmed;
    }

    private double radiusOn(double[] axis) {
        double total = 0.0D;
        for (int i = 0; i < 3; i++) total += this.half[i] * Math.abs(BoxMath.dot(this.axes[i], axis[0], axis[1], axis[2]));
        return total;
    }

    // todo: these three need cleaning up
    private double[] separateBox(OrientedBox otherHullBox, double[] offset) {
        double[] toOther = {otherHullBox.center[0] - this.center[0] - offset[0], otherHullBox.center[1] - this.center[1] - offset[1], otherHullBox.center[2] - this.center[2] - offset[2]};
        // bounding spheres first: boxes whose spheres cannot touch skip the 15 axis test completly
        double reach = this.sphere + otherHullBox.sphere;
        if (BoxMath.lengthSquared(toOther) > reach * reach) return null;

        double[][] tests = this.pairAxes(otherHullBox);
        double minRank = Double.POSITIVE_INFINITY;
        double minDepth = 0.0D;
        int depthAxis = -1;
        double depthSide = 0.0D;

        for (int i = 0; i < tests.length; i++) {
            double[] axis = tests[i];
            double distance = BoxMath.dot(toOther, axis[0], axis[1], axis[2]);
            double depth = this.radiusOn(axis) + otherHullBox.radiusOn(axis) - Math.abs(distance);

            if(depth <= 0.0D) return null;
            double rank = i < FACE_TESTS ? depth : depth*EDGE_BIAS;
            if (rank < minRank) {
                minRank = rank;
                minDepth = depth;

                depthAxis = i;
                depthSide = distance;
            }
        }
        double[] axis = tests[depthAxis];
        double length = (minDepth + SKIN) * (depthSide > 0.0D ? -1.0D : 1.0D);
        return new double[]{axis[0]*length, axis[1] * length, axis[2]*length};
    }

    private double[] sweepBox(OrientedBox otherHullBox, double[] offset, double[] motion) {
        double[] toOther = {otherHullBox.center[0] - this.center[0] - offset[0], otherHullBox.center[1] - this.center[1] - offset[1], otherHullBox.center[2] - this.center[2] - offset[2]};

        // same early out for the sweep, the reach also includes how far the box travels
        double reach = this.sphere + otherHullBox.sphere + Math.sqrt(BoxMath.lengthSquared(motion));
        if (BoxMath.lengthSquared(toOther) > reach * reach) return null;

        double[][] tests = this.pairAxes(otherHullBox);
        double enter = Double.NEGATIVE_INFINITY;
        double exit = Double.POSITIVE_INFINITY;
        int enterAxis = -1;
        double enterSpeed = 0.0D;

        double minDepth = Double.POSITIVE_INFINITY;
        int depthAxis = -1;
        double depthSide = 0.0D;
        for (int i = 0; i < tests.length; i++) {
            double[] axis = tests[i];

            double distance = BoxMath.dot(toOther, axis[0], axis[1], axis[2]);
            double radius = this.radiusOn(axis) + otherHullBox.radiusOn(axis);
            double speed = BoxMath.dot(motion, axis[0], axis[1], axis[2]);
            double depth = radius - Math.abs(distance);
            double rank = i < FACE_TESTS ? depth : depth * EDGE_BIAS;

            if (rank < minDepth) {
                minDepth = rank;
                depthAxis = i;
                depthSide = distance;
            }

            if (Math.abs(speed) < STATIC_SPEED) {
                if (depth <= 0.0D) return null;
                continue;
            }
            double first = (distance - radius) / speed;

            double second = (distance + radius) / speed;
            double low = Math.min(first, second);
            double high = Math.max(first, second);
            if(low > enter){
                enter = low;

                enterAxis = i;
                enterSpeed = speed;
            }
            if (high < exit) exit = high;
            if(enter >= exit) return null;
        }
        if (exit <= 0.0D || enter > 1.0D || enterAxis < 0) return null;
        if(enter >= 0.0D) {
            double[] axis = tests[enterAxis];

            double sign = enterSpeed > 0.0D ? -1.0D : 1.0D;
            double[] normal = {axis[0] * sign, axis[1] * sign, axis[2] * sign};

            if (enterAxis >= FACE_TESTS) normal = BoxMath.facet(normal, motion);
            return new double[]{enter, normal[0], normal[1], normal[2], enterAxis};
        }
        double[] axis = tests[depthAxis];
        double sign = depthSide > 0.0D ? -1.0D : 1.0D;

        double normalX = axis[0] * sign;
        double normalY = axis[1] * sign;
        double normalZ = axis[2] * sign;
        if (BoxMath.dot(motion, normalX, normalY, normalZ) >= 0.0D) return null;
        return new double[]{0.0D, normalX, normalY, normalZ, depthAxis};
    }

    // smallest push to get out of the obstacle, null when theres no overlap
    private double[] separate(AABB obstacle, double[] offset){
        double relX = (obstacle.minX + obstacle.maxX) * 0.5D - this.center[0] - offset[0];
        double relY = (obstacle.minY + obstacle.maxY)*0.5D - this.center[1] - offset[1];
        double relZ = (obstacle.minZ + obstacle.maxZ) * 0.5D - this.center[2] - offset[2];

        double obsHalfX = (obstacle.maxX - obstacle.minX) * 0.5D;
        double obsHalfY = (obstacle.maxY - obstacle.minY)*0.5D;
        double obsHalfZ = (obstacle.maxZ-obstacle.minZ) * 0.5D;
        double minRank = Double.POSITIVE_INFINITY;
        double minDepth = Double.POSITIVE_INFINITY;
        int depthAxis = -1;

        double depthSide = 0.0D;
        for (int i = 0; i < this.testCount; i++) {
            double[] axis = this.tests[i];
            double distance = relX * axis[0] + relY*axis[1] + relZ * axis[2];
            double radius = this.radii[i] + obsHalfX * Math.abs(axis[0]) + obsHalfY * Math.abs(axis[1]) + obsHalfZ * Math.abs(axis[2]);

            double depth = radius - Math.abs(distance);

            if(depth <= 0.0D) return null;
            double rank = i < FACE_TESTS ? depth : depth * EDGE_BIAS;
            if(rank < minRank) {
                minRank = rank;
                minDepth = depth;
                depthAxis = i;
                depthSide = distance;
            }
        }
        double[] axis = this.tests[depthAxis];
        double length = (minDepth + SKIN) * (depthSide > 0.0D ? -1.0D : 1.0D);
        return new double[]{axis[0]*length, axis[1] * length, axis[2] * length};
    }

    // cross products of the world axes and the box axes. a lot of them are zero when the box is axis aligned, addTest skips those
    private void buildTests(){
        for (int i=0; i < 3; i++) {
            this.addTest(this.axes[i][0], this.axes[i][1], this.axes[i][2]);
        }
        this.addTest(1.0D, 0.0D, 0.0D);
        this.addTest(0.0D, 1.0D, 0.0D);
        this.addTest(0.0D,0.0D, 1.0D);
        for(int world = 0; world < 3; world++){
            for (int local = 0; local < 3; local++) {
                double[] localAxis = this.axes[local];
                double worldX = world == 0 ? 1.0D : 0.0D;
                double worldY = world == 1 ? 1.0D : 0.0D;
                double worldZ = world == 2 ? 1.0D : 0.0D;
                this.addTest(worldY * localAxis[2] - worldZ*localAxis[1], worldZ * localAxis[0] - worldX * localAxis[2], worldX * localAxis[1] - worldY * localAxis[0]);
            }
        }
    }

    private void addTest(double xValue, double yValue, double zValue){
        double length = Math.sqrt(xValue * xValue + yValue * yValue + zValue*zValue);
        if(length < PARALLEL_LIMIT) return;
        double[] axis = this.tests[this.testCount];
        axis[0] = xValue / length;
        axis[1] = yValue / length;
        axis[2] = zValue / length;
        double radius = 0.0D;
        for (int i = 0; i < 3; i++) {
            radius += this.half[i] * Math.abs(BoxMath.dot(this.axes[i], axis[0], axis[1], axis[2]));
        }
        this.radii[this.testCount] = radius;
        this.testCount++;
    }

    private double reach(int axis) {
        double extent = 0.0D;
        for (int i = 0; i < 3; i++) {
            extent += this.half[i] * Math.abs(this.axes[i][axis]);
        }
        return extent;
    }
}
