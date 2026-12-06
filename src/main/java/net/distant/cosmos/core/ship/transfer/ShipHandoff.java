package net.distant.cosmos.core.ship.transfer;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

// client side state that bridges a dimension change while riding a ship. Orientation, look direction and motion are remembered before the switch
// and handed back once the new ship entity appears. Timers use wall clock milliseconds because ticks do not run during the loading screen.
public final class ShipHandoff {

    // all wall clock millis and not ticks on purpose, ticks dont run while the dimension loads
    // these timings are all guesses from testing, the handoff feels broken if it forgets too early and weird if it holds on forever
    private static final long ARMED_MILLIS = 10000L;
    private static final long CARRY_MILLIS = 20000L;
    private static final long RECENT_MILLIS = 4000L;
    private static final long HOLD_MILLIS = 4000L;
    private static final long SEATED_FRESH_MILLIS=500L;
    private static final long LOOK_HOLD_MILLIS = 900L;
    private static final double GAP_MAX_TICKS = 60.0D;
    // 50ms per tick
    private static final double NANOS_PER_TICK = 5.0E7D;

    // all static, one player per client so its fine. dont add anything per ship in here
    private static long armedUntil;
    private static long screensUntil;
    private static long carryUntil;
    private static long stamp;
    private static UUID carryShip;
    private static final Quaternionf carryAlign = new Quaternionf();
    private static final Quaternionf lastView = new Quaternionf();
    private static final Quaternionf snapAlign = new Quaternionf();
    private static Vec3 lastOffset = Vec3.ZERO;
    private static Vec3 lastMotion = Vec3.ZERO;
    private static Vec2 lastLook = Vec2.ZERO;
    private static long lastRideNanos;
    private static long seatedStamp;
    private static long lookHoldUntil;
    private static float holdYaw;
    private static float holdPitch;
    private static boolean hasLook;
    private static boolean hasView;
    private static boolean hasSeated;
    private static boolean hasOffset;
    private static boolean snap;

    private ShipHandoff(){
    }

    public static void arm(){
        stamp = System.currentTimeMillis();
        armedUntil = System.currentTimeMillis() + ARMED_MILLIS;
    }

    public static void armScreens() {
        screensUntil = System.currentTimeMillis() + ARMED_MILLIS;
    }

    public static boolean skipsScreens() {
        return isArmed() || System.currentTimeMillis() < screensUntil;
    }

    public static void disarm() {
        armedUntil = 0L;
        hasView = false;
        hasOffset = false;
    }

    public static boolean recent(){
        return System.currentTimeMillis() - stamp < RECENT_MILLIS;
    }

    public static boolean isArmed() {
        return System.currentTimeMillis() < armedUntil;
    }

    public static void carry(UUID spaceshipId, Quaternionf align) {
        carryShip = spaceshipId;
        carryAlign.set(align);
        carryUntil = System.currentTimeMillis() + CARRY_MILLIS;
    }

    public static boolean expects(UUID spaceshipId) {
        return carryShip != null && carryShip.equals(spaceshipId) && System.currentTimeMillis() <= carryUntil;
    }
    // armed and carrying this exact ship, so the new entity is the one the player is about to sit in
    public static boolean boarding(UUID spaceshipId){
        return isArmed() && expects(spaceshipId);
    }

    @Nullable
    public static UUID carriedShip() {
        return isCarrying() ? carryShip : null;
    }

    @Nullable
    public static Quaternionf take(UUID spaceshipId) {
        if(carryShip == null || !carryShip.equals(spaceshipId) || System.currentTimeMillis() > carryUntil) {
            return null;
        }

        carryShip = null;
        snapAlign.set(carryAlign);
        // consumeAlign hands this out once and clears the flag
        snap = true;
        return new Quaternionf(carryAlign);
    }

    @Nullable
    public static Quaternionf carried() {
        if (System.currentTimeMillis() > carryUntil){
            return null;
        }

        return new Quaternionf(carryAlign);
    }

    @Nullable
    public static Quaternionf consumeAlign() {
        if (!snap) return null;
        snap = false;
        return new Quaternionf(snapAlign);
    }

    // takeSeated only hands this out for SEATED_FRESH_MILLIS, so an old view cannot leak into a later dismout
    public static void rememberView(Quaternionf viewRotation) {
        lastView.set(viewRotation);
        hasView = true;
        hasSeated = true;
        seatedStamp = System.currentTimeMillis();
    }

    @Nullable
    public static Quaternionf takeSeated() {
        if(!hasSeated){
            return null;
        }

        hasSeated = false;

        if(System.currentTimeMillis() - seatedStamp > SEATED_FRESH_MILLIS) return null;

        return new Quaternionf(lastView);
    }


    // held for LOOK_HOLD_MILLIS so the position packet that follows a dismount cannot turn the head, see ClientPacketListenerLookMixin
    public static void holdDismountLook(float dismountYaw, float dismountPitch){
        holdYaw=dismountYaw;
        holdPitch = dismountPitch;
        lookHoldUntil = System.currentTimeMillis()+LOOK_HOLD_MILLIS;
    }

    @Nullable
    public static Vec2 dismountLook(){
        if (System.currentTimeMillis() > lookHoldUntil){
            return null;
        }

        return new Vec2(holdYaw, holdPitch);
    }

    public static void rememberOffset(Vec3 offset) {
        lastOffset = offset;
        hasOffset = true;
    }

    public static void rememberLook(float lookYawDegrees, float lookPitchDegrees) {
        lastLook = new Vec2(lookYawDegrees, lookPitchDegrees);
        hasLook = true;
    }

    @Nullable
    public static Vec2 takeLook() {
        if(!hasLook) return null;

        hasLook = false;
        return lastLook;
    }
    public static void rememberMotion(Vec3 velocity) {
        lastMotion = velocity;
        lastRideNanos = Util.getNanos();
    }

    // time between rides as ticks, capped so a long loading screen doesnt throw the ship miles ahead
    public static double gapTicks(){
        if (lastRideNanos == 0L) {
            return 0.0D;
        }

        return Mth.clamp((Util.getNanos() - lastRideNanos) / NANOS_PER_TICK, 0.0D, GAP_MAX_TICKS);
    }

    @Nullable
    public static Vec3 heldMotion() {
        if (!isHolding()) {
            return null;
        }

        if(!isCarrying()) {
            return lastMotion;
        }

        Vector3f spunMotion = new Vector3f((float) lastMotion.x, (float) lastMotion.y, (float) lastMotion.z).rotate(carryAlign);

        return new Vec3(spunMotion.x, spunMotion.y, spunMotion.z);
    }


    public static boolean isHolding() {
        return hasView && isArmed() && System.currentTimeMillis() - stamp < HOLD_MILLIS;
    }

    @Nullable
    public static Quaternionf heldView() {
        if(!isHolding()) {
            return null;
        }


        Quaternionf held = new Quaternionf(lastView);

        if (isCarrying()) {
            // premul bcs the align is in world space, post mul looked wrong
            held.premul(carryAlign);
        }

        return held.normalize();
    }

    @Nullable
    public static Vec3 heldOffset() {
        if (!isHolding() || !hasOffset) return null;

        if (!isCarrying()){
            return lastOffset;
        }
        Vector3f spunOffset = new Vector3f((float) lastOffset.x, (float) lastOffset.y, (float) lastOffset.z).rotate(carryAlign);

        return new Vec3(spunOffset.x, spunOffset.y, spunOffset.z);
    }

    // doesnt clear the last* values, the has* flags make them harmless
    public static void reset() {
        armedUntil = 0L;
        screensUntil = 0L;
        carryUntil = 0L;
        carryShip = null;
        hasView = false;
        hasSeated = false;
        hasOffset = false;
        lookHoldUntil = 0L;
        snap = false;
        hasLook = false;
        lastMotion=Vec3.ZERO;
        lastRideNanos = 0L;
    }

    private static boolean isCarrying(){
        return carryShip != null && System.currentTimeMillis() <= carryUntil;
    }
}
