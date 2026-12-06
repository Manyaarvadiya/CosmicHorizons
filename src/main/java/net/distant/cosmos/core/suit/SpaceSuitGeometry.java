package net.distant.cosmos.core.suit;

import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// geometry of the suited body: pivot, center and head positions, the frame of the hit box and conversions between world space and the body frame
public class SpaceSuitGeometry {
    public static final float PRONE_ANGLE = Mth.HALF_PI;

    public static final float STANDING_HEIGHT = 1.8F;

    public static final float COMPACT_SIZE = 0.55F;
    public static final float COMPACT_EYE = 1.62F;

    // vanilla aabb gets shrunk to this tiny cube, the real collision is the OrientedBox in SpaceSuitCollision
    public static final double CORE_HALF = COMPACT_SIZE * 0.1D;

    // how far the pivot drops when going prone, eye height vs half height
    public static final float CRAWL_DROP = STANDING_HEIGHT * 0.5F - COMPACT_EYE;

    private static final double BOX_SLACK = 0.02D;

    private static final double SWIM_HEAD = 0.25D;

    private static final double CRAWL_BOX_HALF = 0.3D;

    // found this one by trial and error, no formula
    private static final double HEAD_CENTER = 1.64D;

    private static final double CRAWL_PULL = STANDING_HEIGHT * 0.5D-SWIM_HEAD;

    public static void refreshBox(Player player){
        if (player instanceof SpaceSuitBody body && body.cosmos$isCompact()){
            player.setBoundingBox(getBodyBox(player));
        }
    }
    public static Quaternionf getLookFrame(Player player) {
        return new Quaternionf()
                .rotateY(Mth.PI - player.getYRot() * Mth.DEG_TO_RAD)
                .rotateX(-player.getXRot() * Mth.DEG_TO_RAD);
    }
    public static Quaternionf getViewRotation(Player player, float partialTick) {
        return getViewRotation(player, partialTick, false);
    }
    public static Quaternionf getViewRotation(Player player, float partialTick, boolean mirrored) {
        // the PI offsets are there bcs the model faces backwards
        Quaternionf rotation = player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> getHorizonRot(suitMovement, suitMovement.getBodyRot(partialTick)))
                .orElseGet(Quaternionf::new);
        rotation
                .rotateY(Mth.PI - player.getViewYRot(partialTick) * Mth.DEG_TO_RAD)
                .rotateX(-player.getViewXRot(partialTick) * Mth.DEG_TO_RAD)
                .normalize();
        return mirrored ? rotation.rotateY(Mth.PI) : rotation;
    }
    public static Quaternionf getBillboardRotation(Player player, float partialTick, boolean mirrored) {
        return getViewRotation(player, partialTick, mirrored).rotateY(Mth.PI);
    }
    // strips the tilt from a billboard quat but keeps the facing, matrix built by hand
    public static Quaternionf upright(Quaternionf billboard) {
        Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F).rotate(billboard);
        Vector3f upVector = new Vector3f(-normal.x * normal.y, 1.0F - normal.y * normal.y, -normal.z * normal.y);

        float length = upVector.length();

        if(length < 1.0E-4F) return billboard;
        upVector.div(length);
        Vector3f right = upVector.cross(normal, new Vector3f()).normalize();
        return new Quaternionf().setFromNormalized(new Matrix3f(
                right.x, right.y, right.z,
                upVector.x, upVector.y, upVector.z,
                normal.x, normal.y, normal.z)).normalize();
    }
    public static Vec3 getHeadOffset(Player player,float partialTick){
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitMovement -> {
            float blend = Mth.clamp(suitMovement.getProneAngle() / PRONE_ANGLE, 0.0F, 1.0F);

            Vector3f drop = suitMovement.getCrawlOffset();
            return new Vec3(blend * drop.x, blend * drop.y, blend * drop.z);
        }).orElse(Vec3.ZERO);
    }
    public static Vec3 getBodyPivot(Player player, float partialTick) {
        return getHeadOffset(player, partialTick).add(0.0D, player.getEyeHeight(), 0.0D);
    }
    // lerps from the eye height to the prone value while the suit lays down
    public static double getBodyAnchorY(Player player) {
        float blend = player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> Mth.clamp(suitMovement.getProneAngle() / PRONE_ANGLE, 0.0F, 1.0F))
                .orElse(0.0F);
        return Mth.lerp(blend, player.getEyeHeight(), STANDING_HEIGHT * 0.5D + CRAWL_PULL);
    }
    public static Vec3 getBodyCenter(Player player, float partialTick) {
        Vec3 pivot = getBodyPivot(player, partialTick);

        double upToCenter = STANDING_HEIGHT * 0.5D - getBodyAnchorY(player);
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitMovement -> {
            Quaternionf body = new Quaternionf(suitMovement.getBodyRot(partialTick)).normalize();
            Vector3f centerFromPivot = new Vector3f(0.0F, (float) upToCenter, 0.0F).rotate(body);
            return pivot.add(centerFromPivot.x, centerFromPivot.y, centerFromPivot.z);
        }).orElse(pivot.add(0.0D, upToCenter, 0.0D));
    }
    public static double getBoxHalfWidth(boolean swimming){
        return swimming ? CRAWL_BOX_HALF : COMPACT_SIZE * 0.5D - BOX_SLACK;
    }
    public static double getBoxHalfHeight(boolean swimming) {
        return swimming ? CRAWL_BOX_HALF : STANDING_HEIGHT * 0.5D;
    }
    public static Vec3 getBoxCenter(Player player, boolean swimming){
        return swimming ? getHeadCenter(player, 1.0F) : getBodyCenter(player, 1.0F);
    }
    public static Vec3 getHeadCenter(Player player, float partialTick) {
        Vec3 pivot = getBodyPivot(player, partialTick);

        double upToHead = HEAD_CENTER - getBodyAnchorY(player);
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitMovement -> {
            Vector3f headFromPivot = new Vector3f(0.0F, (float) upToHead, 0.0F).rotate(suitMovement.getBodyRot(partialTick).normalize());
            return pivot.add(headFromPivot.x, headFromPivot.y, headFromPivot.z);
        }).orElse(pivot.add(0.0D,upToHead, 0.0D));
    }
    public static Quaternionf getBoxFrame(Player player, float partialTick){
        // mixes in yBodyRot so the box turns with the body
        float bodyYawDegrees = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> suitMovement.getBodyRot(partialTick).rotateY(Mth.PI - bodyYawDegrees * Mth.DEG_TO_RAD).normalize())
                .orElseGet(Quaternionf::new);
    }
    public static AABB getBodyBox(Player player){
        boolean swimming = player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> suitMovement.isSwimming())
                .orElse(false);
        Vec3 center = player.position().add(getBoxCenter(player, swimming));
        return new AABB(
                center.x - CORE_HALF, center.y - CORE_HALF, center.z - CORE_HALF,
                center.x + CORE_HALF, center.y + CORE_HALF, center.z + CORE_HALF);
    }
    public static Vec3 toWorld(Player player, double xValue, double yValue, double zValue) {
        Vec3 unrotated = new Vec3(xValue, yValue, zValue);
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitMovement -> {
            Vector3f spunVec = new Vector3f((float) xValue, (float) yValue, (float) zValue).rotate(getHorizonRot(suitMovement, new Quaternionf(suitMovement.getBodyRot())));
            return new Vec3(spunVec.x, spunVec.y, spunVec.z);
        }).orElse(unrotated);
    }
    public static Vec3 rotateLook(Player player, float xRot, float yRot) {
        float pitchRadians = xRot * Mth.DEG_TO_RAD;

        float yawRadians = -yRot * Mth.DEG_TO_RAD;
        Vector3f look = new Vector3f(Mth.sin(yawRadians) * Mth.cos(pitchRadians), -Mth.sin(pitchRadians), Mth.cos(yawRadians) * Mth.cos(pitchRadians));
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitMovement -> {
            Vector3f turnedLook = look.rotate(getHorizonRot(suitMovement, new Quaternionf(suitMovement.getBodyRot())), new Vector3f());
            return new Vec3(turnedLook.x, turnedLook.y, turnedLook.z);
        }).orElse(new Vec3(look.x, look.y, look.z));
    }
    public static Quaternionf getHorizonRot(SpaceSuitMovementCapability suitMovement, Quaternionf bodyRot){
        return bodyRot.rotateX(-suitMovement.getProneAngle());
    }
    public static Quaternionf toBodyFrame(SpaceSuitMovementCapability suitMovement, Quaternionf delta) {
        float angle = suitMovement.getProneAngle();

        // conjugate by the prone angle to get delta into the body frame
        return angle == 0.0F ? delta : new Quaternionf().rotateX(-angle).mul(delta).rotateX(angle);
    }
}
