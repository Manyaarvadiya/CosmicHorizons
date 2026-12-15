package net.distant.cosmos.core.ship.controller;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.collision.SpaceshipCollision;
import net.distant.cosmos.core.network.ship.ShipLandingPacket;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.distant.cosmos.core.universe.PlanetFrame;
import net.distant.cosmos.core.util.CosmosGravity;
import net.distant.cosmos.Configuration;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

// the flight model: rotation rates, thrust, drag, reverse, super boost, turn manoeuvres and landing. The pure
// maths is in FlightMath.
public class AdvancedController extends SpaceshipController {


    private static final float PITCH_RATE = 2.6F;
    private static final float YAW_RATE = 1.7F;
    private static final float ROLL_RATE = 4.0F;
    // how hard the velocity gets pulled toward the nose while throttling
    private static final double GRIP = 0.045D;
    private static final double SPACE_DRAG = 0.992D;
    private static final double ATMOSPHERE_DRAG = 0.8D;
    private static final float REVERSE_STEP = 0.05F;
    private static final float SUPER_RISE = 0.1F;
    private static final float SUPER_FALL = 0.05F;
    private static final double SUPER_THRUST = 2.6D;
    // spin takes 24 ticks in total and the first 8 are the flip part, see spin()
    private static final float TURN_FLIP_TICKS = 8.0F;
    private static final float TURN_SPIN_TICKS = 24.0F;
    private static final float TURN_BURST_TICKS = 10.0F;
    private static final double TURN_DRAG = 0.95D;
    private static final double TURN_RETRO = 2.0D;
    private static final float LANDING_STEP = 0.024F;
    private static final float LANDING_ALIGN_STEP = 0.03F;
    private static final float FACE_FOLLOW_STEP = 0.06F;
    private static final float LANDING_READY = 0.99F;
    private static final float LANDING_ARRIVED = 0.5F;
    private static final double LANDING_PULL = 0.02D;
    private static final double PULL_FULL_DEPTH=1200.0D;
    private static final double PULL_EDGE = 0.5D;
    private static final double LANDING_LIFT = 0.045D;
    private static final double ESCAPE_DRIFT = 0.015D;
    private static final double LANDING_DRAG = 0.975D;
    private static final double LANDING_MAX_SPEED = 1.0D;
    private static final double LANDING_MAX_TANGENT = 0.9D;
    // landing pull ramps in over this many ticks so you dont get yanked the second you enter the zone
    private static final int PULL_GRACE_TICKS = 100;
    private static final int ARRIVAL_TICKS = 30;
    private static final int LANDING_COOLDOWN = 100;
    private static final int LANDING_REQUEST_COOLDOWN = 60;

    private float pitchRate;
    private float yawRate;
    private float rollRate;
    private float throttleLevel;
    private boolean reverseOpening;
    private boolean reverseWanted;
    private boolean reverseSpent;
    private int turnStage;
    private float turnTicks;
    private float turnFlipFrom;
    private boolean burstPending;
    private final Quaternionf turnStart = new Quaternionf();
    private final Quaternionf landingBase = new Quaternionf();
    private final Quaternionf landingFrom = new Quaternionf();
    private boolean landingBased;
    private boolean landingLocked;
    private float landingBlend;
    private float landingPitch;
    private float landingRoll;
    private int landingCooldown;
    private int arrivalTicks;
    private int landingTicks;
    private double arrivalRadial;
    private double carrySpeed;
    private Planet landingPlanet;
    private Planet facePlanet;
    private PlanetFrame.Face landingFace;

    @Override
    public double getThrottleLevel() {
        return throttleLevel;
    }

    @Override
    public void restore(float throttle, float reverse, float superLevel, float landing) {
        super.restore(throttle, reverse, superLevel, landing);
        throttleLevel = Mth.clamp(throttle, 0.0F, 1.0F);
        reverseOpening = reverse >= 0.5F;
        reverseWanted = false;
        reverseSpent = false;
        landingBased = false;
        landingBlend = 0.0F;
        landingPitch = 0.0F;
        landingRoll = 0.0F;
        arrivalTicks = 0;
        carrySpeed = 0.0D;
        landingTicks = 0;
    }

    @Override
    public void lockLanding(){
        landingLocked = true;
    }

    @Override
    public void carry(double speed) {
        carrySpeed = speed;
    }

    @Override
    // per tick flight update. The rates ease toward the pilot input first, then the first matching state wins: a remote pilot (nothing to do here),
    // a turn manoeuvre, an engaged landing, and otherwise normal flight with reverse, super boost, rotation and thrust.
    public void controlShip(Spaceship spaceship) {
        pitchRate = FlightMath.approach(pitchRate, (float) getPitchAxis() * PITCH_RATE);
        yawRate = FlightMath.approach(yawRate, (float) getYawAxis() * YAW_RATE);
        rollRate = FlightMath.approach(rollRate, (float) getRollAxis() * ROLL_RATE);
        // throttle is forced to 0 while the landing level is mid transition
        throttleLevel = FlightMath.approachThrottle(throttleLevel, isTransforming() ? 0.0F : (float) getThrottleAxis());

        // server just waits for the client when a player flies, position comes from acceptPilotPosition
        if(isPilotedRemotely(spaceship)){
            return;
        }
        if (turnStage != TURN_NONE) {
            advanceTurn(spaceship);
            return;
        }

        boolean inSpace = SpaceSuitMovement.isInSpace(spaceship.level());

        advanceLanding(spaceship, inSpace);

        if (isLandingEngaged()) {
            flyLanding(spaceship, inSpace);
            return;
        }

        advanceReverse(spaceship);
        advanceSuper(spaceship);
        rotate(spaceship);

        if (spaceship.isVehicle()) {
            propel(spaceship);
        }
    }

    @Override
    public void idle() {
        super.idle();
        pitchRate = 0.0F;
        yawRate = 0.0F;
        rollRate  = 0.0F;
        throttleLevel = 0.0F;
        reverseOpening = false;
        reverseWanted = false;
        reverseSpent = false;
        turnStage = TURN_NONE;
        turnTicks = 0.0F;
        turnFlipFrom = 0.0F;
        burstPending = false;
        landingBased = false;
        landingBlend = 0.0F;
        landingPitch = 0.0F;
        landingRoll = 0.0F;
        arrivalTicks = 0;
        carrySpeed = 0.0D;
    }

    @Override
    public boolean startTurn(Spaceship spaceship) {
        if (turnStage != TURN_NONE || isLandingEngaged() || getLandingLevel() > 0.0F
                || !spaceship.isVehicle() || !SpaceSuitMovement.isInSpace(spaceship.level())){
            return false;
        }

        // the flip and burn thing, only in space and only when not landing
        turnStage = TURN_PITCH;
        turnTicks = 0.0F;
        turnFlipFrom = getReverseLevel();
        turnStart.set(spaceship.getRotations());
        return true;
    }

    @Override
    public int getTurnStage() {
        return turnStage;
    }

    @Override
    public float getTurnProgress() {
        if (turnStage == TURN_PITCH) {
            return Mth.clamp(turnTicks / TURN_SPIN_TICKS, 0.0F, 1.0F);
        }

        return turnStage == TURN_BURST ? 1.0F : 0.0F;
    }

    @Override
    public boolean pollBurst(){
        boolean pending = burstPending;
        burstPending = false;
        return pending;
    }

    // landing level strictly between 0 and 1 means the ship is half way through its flight / landing transformation
    private boolean isTransforming() {
        float landing=getLandingLevel();
        return landing > 0.0F && landing < 1.0F;
    }

    private boolean isPilotedRemotely(Spaceship spaceship) {
        return !spaceship.level().isClientSide && spaceship.getControllingPassenger() instanceof Player;
    }

    private void advanceTurn(Spaceship spaceship){
        pitchRate = 0.0F;
        yawRate = 0.0F;
        rollRate = 0.0F;
        setSuperLevel(Math.max(0.0F, getSuperLevel() - SUPER_FALL));
        if(turnStage == TURN_PITCH){
            spaceship.setDeltaMovement(spaceship.getDeltaMovement().scale(TURN_DRAG));
            spin(spaceship);
        }else{
            finishBurst(spaceship);
        }
    }

    private void spin(Spaceship spaceship) {
        turnTicks++;

        float progress = Mth.clamp(turnTicks / TURN_SPIN_TICKS, 0.0F, 1.0F);
        float flipEnd = TURN_FLIP_TICKS / TURN_SPIN_TICKS;
        float pitch = FlightMath.smooth(Mth.clamp((progress - flipEnd) / (1.0F - flipEnd), 0.0F, 1.0F));
        // pitch only starts after the flip part, roll runs the whole time. looked right in game so it stays
        float roll = FlightMath.smooth(progress);
        float reverse = progress < flipEnd
                ? Mth.lerp(progress / flipEnd, turnFlipFrom, 1.0F)
                : 1.0F - (progress - flipEnd) / (1.0F - flipEnd);

        spaceship.setRotations(new Quaternionf(turnStart)
                .rotateX(Mth.PI*pitch)
                .rotateZ(Mth.PI * roll)
                .normalize());
        setReverseLevel(Mth.clamp(reverse, 0.0F, 1.0F));

        if(progress >= 1.0F) {
            turnStage = TURN_BURST;
            turnTicks = 0.0F;
            burstPending = true;
            throttleLevel = 1.0F;
            setReverseLevel(0.0F);
            reverseOpening = false;
        }
    }

    private void finishBurst(Spaceship spaceship) {
        turnTicks++;

        Vector3f forward=new Vector3f(0.0F, 0.0F, -1.0F).rotate(spaceship.getRotations());
        Vec3 direction = new Vec3(forward.x, forward.y, forward.z);

        spaceship.setDeltaMovement(spaceship.getDeltaMovement()
                .add(direction.scale(spaceship.getThrustAcceleration() * TURN_RETRO * throttleLevel)));
        throttleLevel = FlightMath.approachThrottle(throttleLevel, 0.0F);

        if (turnTicks >= TURN_BURST_TICKS) {
            turnStage = TURN_NONE;
            turnTicks = 0.0F;
            reverseSpent = true;
        }
    }
    // the cooldown stuff is there bcs it kept re-engaging right after cancel
    private void advanceLanding(Spaceship spaceship, boolean inSpace) {
        if (landingCooldown > 0) landingCooldown--;

        landingPlanet = inSpace ? findPlanet(spaceship) : null;
        // the cached cube face only means something for the planet it was measured on
        if (landingPlanet != facePlanet) {
            facePlanet = landingPlanet;
            landingFace = null;
        }

        if (landingLocked && landingPlanet == null) {
            landingLocked = false;
        }

        // not in space = always in landing mode
        if (!inSpace && !isLandingEngaged()){
            setLandingEngaged(true);
            landingBased = false;
        }
        if(!isLandingEngaged()) {
            landingTicks = 0;
            setLandingLevel(Math.max(0.0F, getLandingLevel() - LANDING_STEP));

            if(inSpace && landingPlanet != null && landingCooldown == 0
                    && spaceship.isVehicle() && spaceship.level().isClientSide) {
                setLandingEngaged(true);
                landingBased = false;
            }


            return;
        }
        if (inSpace && landingPlanet == null){
            setLandingEngaged(false);
            landingBased = false;
            landingCooldown = LANDING_COOLDOWN;
            landingTicks = 0;
            return;
        }

        landingTicks++;
        setLandingLevel(Math.min(1.0F, getLandingLevel() + LANDING_STEP));
    }

    @Nullable
    private Planet findPlanet(Spaceship spaceship) {
        String dimensionId = spaceship.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);

        if (starScape == null){
            return null;
        }


        return PlanetEntry.findApproaching(starScape, spaceship.position().toVector3f());
    }

    private void flyLanding(Spaceship spaceship, boolean inSpace) {
        Vector3f normal = surfaceNormal(spaceship, inSpace);

        if (landingBased){
            followSurface(normal);
        } else {
            beginLanding(spaceship, normal, inSpace);
        }

        landingBlend = Math.min(1.0F, landingBlend + LANDING_ALIGN_STEP);
        reverseOpening = false;
        reverseWanted = false;
        reverseSpent = false;
        setReverseLevel(Math.max(0.0F, getReverseLevel() - REVERSE_STEP));
        setSuperLevel(Math.max(0.0F, getSuperLevel() - SUPER_FALL));

        // yaw while landing just spins the base frame
        landingBase.rotateY((float) Math.toRadians(yawRate));
        landingPitch = FlightMath.tilt(landingPitch, (float) getPitchAxis());
        landingRoll = FlightMath.tilt(landingRoll, (float) getRollAxis());

        orient(spaceship);
        drift(spaceship, normal, inSpace);
        requestLanding(spaceship, inSpace);
    }

    private Vector3f surfaceNormal(Spaceship spaceship, boolean inSpace){
        if (!inSpace || landingPlanet == null){
            return new Vector3f(0.0F, 1.0F, 0.0F);
        }

        Vector3f point = spaceship.position().toVector3f();

        if (PlanetFrame.cubical()){
            landingFace = PlanetFrame.face(landingPlanet, point, landingFace);
        }

        return PlanetFrame.normal(landingPlanet, point, landingFace);
    }

    private void beginLanding(Spaceship spaceship, Vector3f normal, boolean inSpace) {
        Quaternionf rotation = spaceship.getRotations();
        Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F).rotate(rotation);
        Vector3f upVector = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation);
        Vec3 motion = spaceship.getDeltaMovement();

        boolean arriving = getLandingLevel() > LANDING_ARRIVED;
        Vector3f heading = arriving ? FlightMath.tangent(forward, normal) : null;

        if (heading == null && motion.lengthSqr() > 0.0025D) {
            heading = FlightMath.tangent(new Vector3f((float) motion.x, (float) motion.y, (float) motion.z), normal);
        }
        if (heading == null) heading = FlightMath.tangent(forward, normal);

        if (heading == null) {
            heading = FlightMath.tangent(upVector, normal);
        }

        if(heading == null){
            // keeps falling back until something gives a usable heading, this last one is just any perpendicular vec
            heading = new Vector3f(normal).cross(Math.abs(normal.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        }

        landingBase.set(FlightMath.frame(normal, heading));
        landingFrom.set(rotation);
        landingBlend = arriving ? 1.0F : 0.0F;
        landingPitch = 0.0F;
        landingRoll = 0.0F;
        landingBased = true;

        if (arriving){
            carryTilt(rotation);
            arrive(inSpace);
        }
    }

    // works out the current tilt relativeto the base so it doesnt snap when landing starts
    private void carryTilt(Quaternionf rotation) {
        Matrix3f relative = new Quaternionf(landingBase).invert().mul(rotation).get(new Matrix3f());

        landingRoll = Mth.clamp((float) Math.toDegrees(Math.atan2(-relative.m10(), relative.m00())), -FlightMath.LANDING_LIMIT, FlightMath.LANDING_LIMIT);
        landingPitch = Mth.clamp((float) Math.toDegrees(Math.atan2(-relative.m21(), relative.m22())), -FlightMath.LANDING_LIMIT, FlightMath.LANDING_LIMIT);
    }

    private void arrive(boolean inSpace) {
        arrivalRadial = inSpace ? 0.3D : -0.15D;
        arrivalTicks = ARRIVAL_TICKS;
    }
    private void followSurface(Vector3f normal) {
        Vector3f current=new Vector3f(0.0F, 1.0F, 0.0F).rotate(landingBase);

        if (current.distanceSquared(normal) < 1.0E-10F) {
            return;
        }

        float angle = (float) Math.acos(Mth.clamp(current.dot(normal), -1.0F, 1.0F));
        Quaternionf step = new Quaternionf().rotationTo(current, normal);

        if (angle > FACE_FOLLOW_STEP) {
            step = new Quaternionf().slerp(step, FACE_FOLLOW_STEP / angle);
        }

        landingBase.premul(step).normalize();
    }

    private void orient(Spaceship spaceship) {
        Quaternionf target = new Quaternionf(landingBase)
                .rotateX((float) Math.toRadians(landingPitch))
                .rotateZ((float) Math.toRadians(landingRoll))
                .normalize();

        Quaternionf nextShipOrientation = landingBlend >= 1.0F
                ? target
                : new Quaternionf(landingFrom).slerp(target, FlightMath.smooth(landingBlend)).normalize();

        // if the new rotation clips a block and the current one doesnt, stay where we are
        if(SpaceshipCollision.isBlocked(spaceship, nextShipOrientation) && !SpaceshipCollision.isBlocked(spaceship, spaceship.getRotations())){
            spaceship.setRotations(new Quaternionf(spaceship.getRotations()));
            return;
        }


        spaceship.setRotations(nextShipOrientation);
    }

    private void drift(Spaceship spaceship, Vector3f surface, boolean inSpace) {
        Vec3 normal = new Vec3(surface.x, surface.y, surface.z);
        Vector3f shipUp = new Vector3f(0.0F, 1.0F, 0.0F).rotate(spaceship.getRotations());
        Vec3 thrustDirection = new Vec3(shipUp.x, shipUp.y, shipUp.z);
        double pull;
        double thrust;
        double drag;
        double fallDrag;
        double limit;

        if (inSpace) {
            double pullMul = pullScale(spaceship);
            // locked = we just came from the planet, push away instead of pulling in
            pull = landingLocked ? -ESCAPE_DRIFT : LANDING_PULL * FlightMath.smooth(getLandingLevel()) * pullMul * pullGrace();
            thrust = LANDING_LIFT;
            drag = LANDING_DRAG;
            fallDrag = LANDING_DRAG;
            limit = LANDING_MAX_SPEED*Math.max(1.0D, landingPlanet == null ? 1.0D : pullBoost(pullInward(spaceship), pullDepth()));
        } else {
            double settle = arrivalSettle();
            // ground numbers (pull, climb, drag, limit) all came from flying down onto the same hill over and over, tweak them in game not on paper
            double groundPull = 0.08D*CosmosGravity.getMultiplier(spaceship);

            pull = Mth.lerp(settle, LANDING_PULL, groundPull);
            thrust = Mth.lerp(settle, LANDING_LIFT, groundPull + 0.05D);
            drag = Mth.lerp(settle, LANDING_DRAG, 0.96D);
            fallDrag = Mth.lerp(settle, LANDING_DRAG, 0.98D);
            limit = Mth.lerp(settle, LANDING_MAX_SPEED, 1.0D);
        }

        Vec3 motion = spaceship.getDeltaMovement();
        double radial = motion.dot(normal);
        Vec3 tangent = motion.subtract(normal.scale(radial));
        Vec3 lift = thrustDirection.scale(thrust * throttleLevel);

        // in space the drag hits the radial part before the pull, on the ground its after, felt off the other way
        double fallen = inSpace ? radial * fallDrag - pull : (radial - pull)*fallDrag;

        Vec3 nextVelocity = tangent.scale(drag)
                .add(normal.scale(fallen))
                .add(lift);

        nextVelocity = settleArrival(nextVelocity, normal, inSpace);

        double allowed = Math.max(limit, carrySpeed);

        if (inSpace){
            double speed = nextVelocity.length();

            if (speed > allowed) {
                // bleeds faster in space than in the atmosphere, no clue if 0.95 is the right number, it just felt ok
                nextVelocity = nextVelocity.scale(Math.max(allowed, speed*0.95D) / speed);
            }
        } else {
            nextVelocity = limitGround(nextVelocity, normal, allowed);
        }

        // carry speed bleeds off until its under the limit, then it just drops to 0
        // took me way too long to find why the ship kept sliding off after landing, the carried speed has to die on its own or it drags forever
        carrySpeed = carrySpeed * 0.97D > limit ? carrySpeed * 0.97D : 0.0D;

        if (arrivalTicks > 0) arrivalTicks--;

        spaceship.setDeltaMovement(nextVelocity);
    }

    // only an upward radial part counts toward the limit. falling is never capped, otherwise the limit would turn into a terminal velocty
    private Vec3 limitGround(Vec3 motion, Vec3 normal, double allowed) {
        double radial = motion.dot(normal);
        Vec3 tangent = motion.subtract(normal.scale(radial));
        double rise = Math.max(radial, 0.0D);
        double speed = Math.sqrt(tangent.lengthSqr() + rise * rise);

        if(speed <= allowed) {
            return motion;
        }

        double factor = Math.max(allowed, speed * 0.985D) / speed;

        return tangent.scale(factor).add(normal.scale(radial > 0.0D ? radial * factor : radial));
    }

    private double pullGrace() {
        // smoothstep again, same as FlightMath.smooth() but in double
        double ramp = Mth.clamp((double) landingTicks / PULL_GRACE_TICKS, 0.0D, 1.0D);

        return ramp*ramp * (3.0D - 2.0D*ramp);
    }

    private double arrivalSettle() {
        if(arrivalTicks <= 0) {
            return 1.0D;
        }

        double done = 1.0D - (double) arrivalTicks / ARRIVAL_TICKS;

        return done * done*(3.0D - 2.0D * done);
    }

    private Vec3 settleArrival(Vec3 motion, Vec3 normal, boolean inSpace) {
        if (arrivalTicks <= 0){
            return motion;
        }

        double radial=motion.dot(normal);
        Vec3 tangent = motion.subtract(normal.scale(radial));
        double wanted = inSpace ? Math.max(radial, arrivalRadial) : Math.min(radial, arrivalRadial);
        double tangentSpeed = tangent.length();

        radial += Mth.clamp(wanted - radial, -0.02D, 0.02D);
        if (!inSpace && tangentSpeed > LANDING_MAX_TANGENT){
            tangent = tangent.scale(Math.max(LANDING_MAX_TANGENT, tangentSpeed * 0.97D) / tangentSpeed);
        }

        return tangent.add(normal.scale(radial));
    }

    private double pullScale(Spaceship spaceship) {
        if (landingPlanet == null) return 1.0D;

        double inward = pullInward(spaceship);
        double depth = pullDepth();
        double size = Mth.clamp(depth / PULL_FULL_DEPTH, 0.6D, 1.0D);

        return size * (PULL_EDGE + (1.0D - PULL_EDGE) * inward) * pullBoost(inward, depth);
    }

    // sin(pi * inward) is 0 at both ends of the zone and 1 in the middle, so the extra pull peaks half way in and fades out again towards the surface
    private double pullBoost(double inward, double depth){
        double boost = Mth.clamp(depth / 4000.0D, 1.0D, 4.0D);

        return 1.0D + (boost - 1.0D) * Math.sin(Math.PI * inward);
    }

    private double pullDepth(){
        double reach = PlanetEntry.approachRadius(landingPlanet);

        return Math.max(reach - PlanetEntry.landingRadius(landingPlanet), 1.0D);
    }

    private double pullInward(Spaceship spaceship){
        double distance = PlanetFrame.reach(landingPlanet, spaceship.position().toVector3f());
        double reach = PlanetEntry.approachRadius(landingPlanet);

        return Mth.clamp((reach - distance) / pullDepth(), 0.0D, 1.0D);
    }

    // client only. asks the server for the dimension switch once were low enough or waited long enough
    private void requestLanding(Spaceship spaceship, boolean inSpace) {
        if (!inSpace || landingPlanet == null || landingCooldown > 0 || landingLocked
                || getLandingLevel() < LANDING_READY || !spaceship.level().isClientSide){
            return;
        }

        Vector3f point = spaceship.position().toVector3f();
        double distance = PlanetFrame.reach(landingPlanet, point);

        if (distance > PlanetEntry.landingRadius(landingPlanet)) {
            return;
        }

        if(landingTicks < requestTicks() && distance > lastChance()){
            return;
        }

        surfaceNormal(spaceship, true);
        int faceIndex = landingFace != null ? landingFace.index() : PlanetFrame.NO_FACE;

        landingCooldown = LANDING_REQUEST_COOLDOWN;
        // the quat takes the face normal to world up, so the other side starts flat on that face
        ShipHandoff.carry(spaceship.getUUID(), PlanetFrame.alignment(landingPlanet, point, landingFace));
        CosmosNetworkHandler.INSTANCE.sendToServer(new ShipLandingPacket(landingPlanet.dimensionId, faceIndex));
    }

    private int requestTicks() {
        return Math.min(200, (int) (pullDepth()*0.5D));
    }

    private double lastChance() {
        double surface = PlanetEntry.surfaceRadius(landingPlanet);

        return surface + (PlanetEntry.landingRadius(landingPlanet) - surface) * 0.5D;
    }

    private void advanceReverse(Spaceship spaceship) {
        boolean held = SpaceSuitMovement.isInSpace(spaceship.level()) && getBrakeAxis() > 0.0D && getLandingLevel() <= 0.0F;

        if (!held){
            reverseSpent = false;
        }

        reverseWanted = held && !reverseSpent;
        float reverseNow = getReverseLevel();

        if (reverseNow <= 0.0F) {
            // only starts opening when were actually moving
            // 4.0E-4 is 0.02 blocks a tick squared, under that its basicly parked
            reverseOpening = reverseWanted && spaceship.getDeltaMovement().lengthSqr() > 4.0E-4D;
        } else if (reverseNow >= 1.0F) {
            reverseOpening = reverseWanted;
        }
        setReverseLevel(Mth.clamp(reverseNow + (reverseOpening ? REVERSE_STEP : -REVERSE_STEP), 0.0F, 1.0F));
    }

    private void advanceSuper(Spaceship spaceship) {
        boolean wanted = SpaceSuitMovement.isInSpace(spaceship.level())
                && getSuperAxis() > 0.0D
                && getThrottleAxis() > 0.0D
                && getReverseLevel() <= 0.0F
                && getLandingLevel() <= 0.0F;

        setSuperLevel(Mth.clamp(getSuperLevel() + (wanted ? SUPER_RISE : -SUPER_FALL), 0.0F, 1.0F));
    }


    private Vec3 reverseBurn(Vec3 motion){
        double speed = motion.length();
        double burn = burnFor(speed);

        if(speed <= burn) {
            reverseSpent = true;
            // burn eats a chunk of speed every tick, once below it the ship just stops dead
            return Vec3.ZERO;
        }

        return motion.scale((speed - burn) / speed);
    }

        public static double burnFor(double speed){
        return FlightMath.burnFor(speed);
    }

        public static float brakeStrength(double speed){
        return FlightMath.brakeStrength(speed);
    }

    private void rotate(Spaceship spaceship) {
        // still writes a copy of the rotation: setRotations moves the current value into rotationsO, so previous and current stay equal and the interpolation holds still
        if (pitchRate == 0.0F && yawRate == 0.0F && rollRate == 0.0F) {
            spaceship.setRotations(new Quaternionf(spaceship.getRotations()));
            return;
        }
        // order matters, z then y then x. swapped it once and the ship went off
        float roll = (float) Math.toRadians(rollRate);
        float yaw = (float) Math.toRadians(yawRate);
        float pitch = (float) Math.toRadians(pitchRate);

        Quaternionf nextShipOrientation = new Quaternionf(spaceship.getRotations())
                .rotateZ(roll)
                .rotateY(yaw)
                .rotateX(pitch)
                .normalize();

        if (isTurningIntoObstacle(spaceship, nextShipOrientation)){
            pitchRate = 0.0F;
            yawRate = 0.0F;
            rollRate = 0.0F;
            spaceship.setRotations(new Quaternionf(spaceship.getRotations()));
            return;
        }

        spaceship.setRotations(nextShipOrientation);
    }

    private boolean isTurningIntoObstacle(Spaceship spaceship, Quaternionf nextShipOrientation) {
        if (!spaceship.isFlightMode()) {
            return false;
        }

        return SpaceshipCollision.isBlocked(spaceship, nextShipOrientation)
                && !SpaceshipCollision.isBlocked(spaceship, spaceship.getRotations());
    }

    private void propel(Spaceship spaceship) {
        Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F).rotate(spaceship.getRotations());
        Vec3 direction = new Vec3(forward.x, forward.y, forward.z);
        Vec3 motion = spaceship.getDeltaMovement();

        // atmosphere: throttle is direct speed, none of the thrust accel stuff
        if (!SpaceSuitMovement.isInSpace(spaceship.level())) {
            spaceship.setDeltaMovement(motion
                    .scale(ATMOSPHERE_DRAG)
                    .add(direction.scale(getThrottleAxis() * spaceship.getSpeed())));
            return;
        }

        Vec3 steered = motion;
        double speed = motion.length();
        float reverse = getReverseLevel();
        float boost = getSuperLevel();

        if(throttleLevel > 0.0F && reverse <= 0.0F && speed > 0.02D){
            // bends the velocity toward the nose so it doesnt feel like ice. not while braking
            steered = motion.lerp(direction.scale(speed), GRIP*throttleLevel);
        }

        Vec3 nextVelocity = steered
                .scale(SPACE_DRAG)
                .add(direction.scale(throttleLevel * (1.0F - reverse)*spaceship.getThrustAcceleration() * (1.0D + SUPER_THRUST * boost)));

        if (reverse >= 1.0F && reverseWanted) {
            nextVelocity = reverseBurn(nextVelocity);
        }

        double limit = spaceship.getMaxSpaceSpeed() * (1.0D + Configuration.superSpeed * boost);
        if (nextVelocity.lengthSqr() > limit * limit){
            double ratio = limit / nextVelocity.length();
            // over the limit: with super its clamped hard, without it bleeds off slowly
            nextVelocity = nextVelocity.scale(boost > 0.0F ? ratio : Math.max(ratio, 0.985D));
        }

        spaceship.setDeltaMovement(nextVelocity);
    }

}
