package net.distant.cosmos.core.capability.suit;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraftforge.common.util.INBTSerializable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

// per player suit state: body orientation (current, previous and target), spring sway, crawl animation, buffered look input and thrust input
// only the body rotation, swim flag, prone angle and crawl offset are saved, everything else is rebuilt every tick
public class SpaceSuitMovementCapability implements INBTSerializable<CompoundTag> {
    // spring numbers for tickSway. more stiffness = snappier, damping 0.5 stops it ringing forever
    private static final float SWAY_STIFFNESS = 0.1F;
    private static final float SWAY_DAMPING = 0.5F;

    private static final float CRAWL_BLEND = 0.12F;
    private final Quaternionf bodyRot = new Quaternionf();
    private final Quaternionf bodyRotO = new Quaternionf();
    private final Quaternionf targetRot = new Quaternionf();
    private final Vector4f swayOffsets = new Vector4f();
    private final Vector4f previousSwayOffsets = new Vector4f();
    private final Vector4f swayVel = new Vector4f();
    private final Quaternionf swayBody = new Quaternionf();
    private boolean swayBodyValid;
    private float proneAngle;
    private final Vector3f crawlOffset = new Vector3f(0.0F, SpaceSuitGeometry.CRAWL_DROP, 0.0F);
    private float crawlSpeed;
    private float crawlPhase;
    private float crawlPhaseO;
    private float crawlAmount;
    private float crawlAmountO;
    private float lookYaw;
    private float lookPitch;
    private final Vector3f thrust = new Vector3f();
    private final Quaternionf thrustBody = new Quaternionf();
    private final Vector3f thrustSpin = new Vector3f();
    private boolean thrustBodyValid;
    private boolean boosting;
    private boolean stabilizing;
    private boolean live;
    private boolean releasing;
    private boolean swimming;

    public Quaternionf getBodyRot(){ return bodyRot; }

    public Quaternionf getBodyRotO(){ return bodyRotO; }

    public Quaternionf getTargetRot(){ return targetRot; }

    public Quaternionf getBodyRot(float partialTick) {
        if (live) return new Quaternionf(bodyRot);
        return bodyRotO.slerp(bodyRot, partialTick, new Quaternionf());
    }
    public void setLive(boolean live) {
        this.live = live;
    }
    public boolean isSwimming() {
        return swimming;
    }
    public void setSwimming(boolean swimming) {
        this.swimming = swimming;
    }
    public float getProneAngle(){
        return proneAngle;
    }
    public void setProneAngle(float proneAngle) {
        this.proneAngle = proneAngle;
    }
    public Vector3f getCrawlOffset() {
        return crawlOffset;
    }
    public void setCrawlOffset(Vector3f crawlOffset){
        this.crawlOffset.set(crawlOffset);
    }
    public boolean isReleasing() {
        return releasing;
    }
    public void setReleasing(boolean releasing){
        this.releasing = releasing;
    }
    public void captureBodyRot(){
        bodyRotO.set(bodyRot);
    }
    public void setBodyRot(Quaternionf quaternion) {
        bodyRotO.set(bodyRot);

        bodyRot.set(quaternion);
        targetRot.set(quaternion);
    }
    public void setBodyRotImmediate(Quaternionf quaternion) {
        bodyRot.set(quaternion);

        bodyRotO.set(quaternion);
        targetRot.set(quaternion);
    }
    public void turnBodyRot(Quaternionf delta){
        bodyRot.mul(delta).normalize();
        targetRot.mul(delta).normalize();
    }
    public void smoothBodyRot(float factor) {
        bodyRot.slerp(targetRot, factor).normalize();
    }
    public void bakeBodyRot(Quaternionf yawDelta, Quaternionf delta) {
        bodyRot.mul(delta).normalize();

        bodyRotO.mul(yawDelta).normalize();

        targetRot.mul(delta).normalize();
    }
    // spring towards the target: stiffness pulls, damping fights the velocity. one NaN would stay in the spring forever, so a non finite state resets it
    public void tickSway(Vector4f target) {
        previousSwayOffsets.set(swayOffsets);

        Vector4f accel = new Vector4f(target).sub(swayOffsets).mul(SWAY_STIFFNESS).fma(-SWAY_DAMPING, swayVel);
        swayVel.add(accel);
        swayOffsets.add(swayVel);

        if(!swayOffsets.isFinite() || !swayVel.isFinite()) resetSway();
    }
    // the phase advances with the smoothed speed, so turning around runs the limb cycle backwards instead of jumping
    public void tickCrawl(float speed, float stride, float reach){
        crawlPhaseO = crawlPhase;

        crawlAmountO = crawlAmount;

        crawlSpeed += (speed - crawlSpeed)*CRAWL_BLEND;
        crawlPhase += crawlSpeed*stride;
        crawlAmount = Mth.clamp(Math.abs(crawlSpeed)*reach, 0.0F, 1.0F);
    }
    public float getCrawlPhase(float partialTick){
        return Mth.lerp(partialTick, crawlPhaseO, crawlPhase);
    }
    public float getCrawlAmount(float partialTick) {
        return Mth.lerp(partialTick, crawlAmountO, crawlAmount);
    }
    // rotation since the previous call, identity on the first one
    public Quaternionf takeBodyDelta(Quaternionf current){
        Quaternionf delta = new Quaternionf();

        if (swayBodyValid){
            swayBody.conjugate(delta).mul(current);
        }
        swayBody.set(current);
        swayBodyValid = true;
        return delta;
    }
    public Vector4f getSway(float partialTick) {
        return previousSwayOffsets.lerp(swayOffsets, partialTick, new Vector4f());
    }
    public void addLook(float yaw, float pitch) {
        lookYaw += yaw;
        lookPitch += pitch;
    }
    // look input is buffered by addLook and read once, taking it clears it
    public float takeLookYaw(){
        float yawSinceLastTake = lookYaw;

        lookYaw = 0.0F;
        return yawSinceLastTake;
    }
    public float takeLookPitch() {
        float pitchSinceLastTake = lookPitch;

        lookPitch=0.0F;
        return pitchSinceLastTake;
    }
    public Vector3f getThrust() {
        return thrust;
    }
    public boolean isBoosting(){
        return boosting;
    }
    public boolean isStabilizing() {
        return stabilizing;
    }
    // the thrust comes from a client packet, so non finite values are zeroed and anything longer than 1 is normalised
    public void setThrust(Vector3f thrust, boolean boosting, boolean stabilizing) {
        this.thrust.set(thrust);

        if (!this.thrust.isFinite()){
            this.thrust.zero();
        }else if (this.thrust.lengthSquared() > 1.0F){
            this.thrust.normalize();
        }

        this.boosting = boosting;
        this.stabilizing = stabilizing;
    }
    public Quaternionf takeThrustDelta(Quaternionf current) {
        Quaternionf delta = new Quaternionf();

        if (thrustBodyValid){
            current.mul(thrustBody.conjugate(new Quaternionf()), delta);
        }
        thrustBody.set(current);
        thrustBodyValid = true;
        return delta;
    }
    public Vector3f takeSpinDelta(Vector3f current){
        Vector3f delta=current.sub(thrustSpin, new Vector3f());
        thrustSpin.set(current);
        return delta;
    }
    public void resetThrust(){
        thrust.zero();

        thrustSpin.zero();
        boosting = false;
        stabilizing = false;
        thrustBodyValid = false;
    }
    public void resetSway() {
        crawlSpeed = 0.0F;

        crawlAmount = 0.0F;

        crawlAmountO = 0.0F;
        lookYaw = 0.0F;
        lookPitch = 0.0F;
        swayBodyValid = false;
        swayOffsets.zero();

        previousSwayOffsets.zero();

        swayVel.zero();
    }
    @Override
    public CompoundTag serializeNBT() {
        CompoundTag suitMovementSaveTag = new CompoundTag();

        suitMovementSaveTag.putFloat("rx", bodyRot.x); suitMovementSaveTag.putFloat("ry", bodyRot.y);
        suitMovementSaveTag.putFloat("rz", bodyRot.z); suitMovementSaveTag.putFloat("rw", bodyRot.w);
        suitMovementSaveTag.putFloat("rxO", bodyRotO.x); suitMovementSaveTag.putFloat("ryO", bodyRotO.y);
        suitMovementSaveTag.putFloat("rzO", bodyRotO.z); suitMovementSaveTag.putFloat("rwO", bodyRotO.w);
        suitMovementSaveTag.putBoolean("swim", swimming);

        suitMovementSaveTag.putFloat("prone", proneAngle);
        suitMovementSaveTag.putFloat("cx", crawlOffset.x); suitMovementSaveTag.putFloat("cy", crawlOffset.y); suitMovementSaveTag.putFloat("cz", crawlOffset.z);
        return suitMovementSaveTag;
    }
    // a missing tag reads as the zero quaternion, which is not a rotation, so it falls back to identity
    @Override
    public void deserializeNBT(CompoundTag suitMovementSaveTag) {
        bodyRot.set(suitMovementSaveTag.getFloat("rx"), suitMovementSaveTag.getFloat("ry"), suitMovementSaveTag.getFloat("rz"), suitMovementSaveTag.getFloat("rw"));

        bodyRotO.set(suitMovementSaveTag.getFloat("rxO"), suitMovementSaveTag.getFloat("ryO"), suitMovementSaveTag.getFloat("rzO"), suitMovementSaveTag.getFloat("rwO"));

        if (bodyRot.lengthSquared() == 0) bodyRot.identity();
        if (bodyRotO.lengthSquared() == 0) bodyRotO.identity();
        targetRot.set(bodyRot);
        swimming = suitMovementSaveTag.getBoolean("swim");

        proneAngle = suitMovementSaveTag.getFloat("prone");

        if (suitMovementSaveTag.contains("cy")) crawlOffset.set(suitMovementSaveTag.getFloat("cx"), suitMovementSaveTag.getFloat("cy"), suitMovementSaveTag.getFloat("cz"));
    }
}
