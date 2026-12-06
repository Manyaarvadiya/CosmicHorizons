package net.distant.cosmos.core.ship.controller;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import javax.annotation.Nullable;

// base for ship controllers: holds the pilot input axes and the throttle / reverse / super / landing levels, and reads / writes the input from nbt
public abstract class SpaceshipController {

    private static final String ROTATION_X = "rotationX";
    private static final String ROTATION_Y = "rotationY";
    private static final String ROTATION_Z = "rotationZ";
    private static final String ROTATION_W = "rotationW";

    // turn stages as ints
    public static final int TURN_NONE = 0;
    public static final int TURN_PITCH = 1;
    public static final int TURN_BURST = 2;

    private double yawAxis;
    private double pitchAxis;
    private double rollAxis;
    private double throttleAxis;
    private double brakeAxis;
    private double superAxis;
    private float reverseLevel;
    private float superLevel;
    private float landingLevel;
    private boolean landingEngaged;

    public double getYawAxis() {
        return yawAxis;
    }

    public void setYawAxis(double yawAxis) {
        this.yawAxis = yawAxis;
    }

    public double getPitchAxis(){
        return pitchAxis;
    }
    public void setPitchAxis(double pitchAxis) {
        this.pitchAxis = pitchAxis;
    }

    public double getRollAxis(){
        return rollAxis;
    }

    public void setRollAxis(double rollAxis) {
        this.rollAxis = rollAxis;
    }

    public double getThrottleAxis() {
        return throttleAxis;
    }

    public void setThrottleAxis(double throttleAxis) {
        this.throttleAxis = throttleAxis;
    }

    public double getBrakeAxis(){
        return brakeAxis;
    }

    public void setBrakeAxis(double brakeAxis) {
        this.brakeAxis = brakeAxis;
    }

    public double getSuperAxis(){
        return superAxis;
    }

    public void setSuperAxis(double superAxis){
        this.superAxis = superAxis;
    }

    // same as the axis here, the advanced controller overrides it with the smoothed level
    public double getThrottleLevel() {
        return throttleAxis;
    }

    public float getReverseLevel() {
        return reverseLevel;
    }

    public void setReverseLevel(float reverseLevel) {
        this.reverseLevel = reverseLevel;
    }

    public float getSuperLevel(){
        return superLevel;
    }

    public void setSuperLevel(float superLevel){
        this.superLevel = superLevel;
    }

    public float getLandingLevel(){
        return landingLevel;
    }

    public void setLandingLevel(float landingLevel) {
        this.landingLevel = Mth.clamp(landingLevel, 0.0F, 1.0F);
    }
    public boolean isLandingEngaged(){
        return landingEngaged;
    }

    public void setLandingEngaged(boolean landingEngaged){
        this.landingEngaged = landingEngaged;
    }

    // empty hooks on purpose, advanced controller overrides them
    public void lockLanding(){
    }

    public void carry(double speed){
    }

    public abstract void controlShip(Spaceship spaceship);

    public boolean startTurn(Spaceship spaceship) {
        return false;
    }

    public int getTurnStage(){
        return TURN_NONE;
    }

    public float getTurnProgress() {
        return 0.0F;
    }

    public boolean pollBurst(){
        return false;
    }

    public void restore(float throttle, float reverse, float superLevel, float landing) {
        // throttle param isnt used in the base, only the advanced one stores it
        this.reverseLevel = Mth.clamp(reverse, 0.0F, 1.0F);
        this.superLevel = Mth.clamp(superLevel, 0.0F, 1.0F);
        this.landingLevel = Mth.clamp(landing, 0.0F, 1.0F);
        // halfway or more counts as landing
        this.landingEngaged = landing >= 0.5F;
    }

    // called when nobody is flying, resets everything except the landing stuff
    public void idle() {
        yawAxis = 0.0D;
        pitchAxis = 0.0D;
        rollAxis = 0.0D;
        throttleAxis = 0.0D;
        brakeAxis = 0.0D;
        superAxis = 0.0D;
        reverseLevel = 0.0F;
        superLevel = 0.0F;
    }

    public void setInput(CompoundTag packetPayloadTag) {
        yawAxis=readAxis(packetPayloadTag, "yawAxis");
        pitchAxis = readAxis(packetPayloadTag, "pitchAxis");
        rollAxis=readAxis(packetPayloadTag, "rollAxis");
        throttleAxis = readAxis(packetPayloadTag, "throttleAxis");
        brakeAxis = readAxis(packetPayloadTag, "brakeAxis");
        superAxis = readAxis(packetPayloadTag, "superAxis");
        reverseLevel = readLevel(packetPayloadTag, "reverseLevel");
        superLevel = readLevel(packetPayloadTag, "superLevel");
        landingLevel = readLevel(packetPayloadTag, "landingLevel");
        landingEngaged = packetPayloadTag.getBoolean("landingEngaged");
    }

    public CompoundTag serializeInput() {
        CompoundTag packetPayloadTag = new CompoundTag();
        packetPayloadTag.putDouble("yawAxis", yawAxis);
        packetPayloadTag.putDouble("pitchAxis", pitchAxis);
        packetPayloadTag.putDouble("rollAxis", rollAxis);
        packetPayloadTag.putDouble("throttleAxis", throttleAxis);
        packetPayloadTag.putDouble("brakeAxis", brakeAxis);
        packetPayloadTag.putDouble("superAxis", superAxis);
        packetPayloadTag.putFloat("reverseLevel", reverseLevel);
        packetPayloadTag.putFloat("superLevel", superLevel);
        packetPayloadTag.putFloat("landingLevel", landingLevel);
        packetPayloadTag.putBoolean("landingEngaged", landingEngaged);
        return packetPayloadTag;
    }

    // there has to be a better way to shove this in
    public CompoundTag serializeInput(Quaternionf rotation){
        CompoundTag packetPayloadTag = serializeInput();
        packetPayloadTag.putFloat(ROTATION_X, rotation.x);
        packetPayloadTag.putFloat(ROTATION_Y, rotation.y);
        packetPayloadTag.putFloat(ROTATION_Z, rotation.z);
        packetPayloadTag.putFloat(ROTATION_W, rotation.w);
        return packetPayloadTag;
    }

    @Nullable
    public static Quaternionf readRotation(CompoundTag packetPayloadTag){
        if(!packetPayloadTag.contains(ROTATION_W)) return null;

        Quaternionf rotation = new Quaternionf(
                packetPayloadTag.getFloat(ROTATION_X),
                packetPayloadTag.getFloat(ROTATION_Y),
                packetPayloadTag.getFloat(ROTATION_Z),
                packetPayloadTag.getFloat(ROTATION_W)
        );

        // dont trust what the client sends, nan or zero quats get thrown out
        float lengthSquared = rotation.lengthSquared();
        if(!Float.isFinite(lengthSquared) || lengthSquared < 1.0E-6F) return null;

        return rotation.normalize();
    }

    private static float readLevel(CompoundTag packetPayloadTag, String levelKey) {
        float rawLevel = packetPayloadTag.getFloat(levelKey);
        return Float.isFinite(rawLevel) ? Mth.clamp(rawLevel, 0.0F, 1.0F) : 0.0F;
    }

    private static double readAxis(CompoundTag packetPayloadTag, String axisKey){
        double rawAxis = packetPayloadTag.getDouble(axisKey);
        return Double.isFinite(rawAxis) ? Mth.clamp(rawAxis, -1.0D, 1.0D) : 0.0D;
    }
}
