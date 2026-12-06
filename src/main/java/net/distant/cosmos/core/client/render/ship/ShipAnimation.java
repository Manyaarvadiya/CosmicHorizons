package net.distant.cosmos.core.client.render.ship;
import net.distant.cosmos.api.ship.client.ShipLook;
import net.distant.cosmos.api.ship.client.ShipLooks;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.soul.shade.api.buffer.SoulBuffer;
import net.soul.shade.api.buffer.model.GLBSoulBuffer;
import net.soul.shade.api.buffer.model.ModelData;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import net.soul.shade.impl.client.loader.buffer.shard.model.SkeletalAnimator;
import net.soul.shade.impl.client.loader.buffer.shard.model.SkeletalBone;
import org.joml.Matrix4f;
import org.lwjgl.assimp.AIAnimation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ShipAnimation {

    // animation ids first (indexes into the animation array of the ship model), then the
    // stick timings as positions inside the clip, then how far the stick physicaly
    // moves. step constants are per tick
    private static final int CABIN = 0;
    private static final int LANDING = 1;
    private static final int CABIN_LANDED= 2;
    private static final int REVERSAL = 3;
    private static final int LEFT_UP_DOWN = 4;
    private static final int LEFT_LEFT_RIGHT = 5;
    private static final int RIGHT_LEFT_RIGHT = 6;
    private static final int RIGHT_UP_DOWN = 7;
    private static final int RIGHT_BRAKE = 8;
    private static final float STICK_START_TIME = 0.25F;
    private static final float STICK_HALF_TIME = 0.4375F;
    private static final float STICK_TOP_TIME = 0.625F;
    private static final float STICK_SIDE_CENTRE = 0.5F;
    private static final float STICK_SIDE_TIME = 0.25F;
    private static final float STICK_SIDE_REACH = 0.6F;
    private static final float STICK_BACK_REACH = 0.8F;
    private static final float STICK_FORWARD_REACH = 0.8F;
    private static final float BRAKE_END_TIME = 1.25F;
    private static final float BRAKE_RAISE = 0.35F;
    private static final float STICK_FOLLOW = 0.2F;
    private static final float STICK_SEAT_STEP = 0.07F;
    private static final float CABIN_OPEN_STEP = 0.08F;
    private static final float CABIN_CLOSE_STEP = 0.06F;
    private static final int CABIN_CLOSE_TICKS = 60;
    private static final int CABIN_SEAT_TICKS = 14;
    private static final float DEFAULT_TICKS_PER_SECOND = 25.0F;
    private static final float EPSILON = 1.0E-4F;
    private static final float LANDED_FULL = 0.999F;
    private static final int BONES= 250;
    private static final Matrix4f IDENTITY= new Matrix4f();
    private static final Matrix4f SCRATCH = new Matrix4f();

    private static final long KEEP_TICKS = 1200L;
    private static final int MAX_STATES = 32;

    private static final Map<UUID, WobbleState> STATES = new HashMap<>();
    private static List<Matrix4f> rest;
    // per ship model, a custom ship brings its own skeleton. -1 means looked up and not there
    private static final Map<ResourceLocation, Integer> POD_INDEXES = new HashMap<>();

    private ShipAnimation() {
    }
    public static List<Matrix4f> pose(Spaceship spaceship, float partialTick) {
        GLBSoulBuffer buffer = find(ShipLooks.of(spaceship));

        if(buffer == null){
            return rest();
        }

        WobbleState wobbleState = STATES.get(spaceship.getUUID());
        if(wobbleState == null || wobbleState.buffer != buffer) {
            wobbleState = WobbleState.create(buffer);

            if(wobbleState == null) return rest();
            STATES.put(spaceship.getUUID(), wobbleState);
        }

        if(STATES.size() > MAX_STATES){
            long time = spaceship.level().getGameTime();
            WobbleState current = wobbleState;
            STATES.values().removeIf(other -> other != current && time - other.tick > KEEP_TICKS);
        }

        boolean occupied = !spaceship.getPassengers().isEmpty() || ShipHandoff.boarding(spaceship.getUUID());
        boolean aimedAt = Minecraft.getInstance().crosshairPickEntity == spaceship;
        boolean local=spaceship.level().isClientSide && spaceship.isControlledByLocalInstance();
        float pitchAxis = local ? (float) spaceship.getController().getPitchAxis() : 0.0F;
        // system.out.println("pitch " + pitch);
        float yawAxis = local ? (float) spaceship.getController().getYawAxis() : 0.0F;
        float rollAxis = local ? (float) spaceship.getController().getRollAxis() : 0.0F;
        float throttle= Mth.clamp(spaceship.getThrottle(), 0.0F, 1.0F);
        float hyper= Mth.clamp(spaceship.getSuperLevel(), 0.0F, 1.0F);
        float landing = Mth.clamp(spaceship.getLandingLevel(), 0.0F, 1.0F);

        return wobbleState.pose(spaceship.getReverseLevel(), landing, occupied, aimedAt, pitchAxis, yawAxis, rollAxis, throttle, hyper, spaceship.level().getGameTime(), partialTick);
    }

    public static float landing(Spaceship spaceship) {
        WobbleState wobbleState = STATES.get(spaceship.getUUID());
        return wobbleState != null ? wobbleState.landingEased : ease(spaceship.getLandingLevel());
    }
    public static float level(Spaceship spaceship) {
        WobbleState wobbleState =STATES.get(spaceship.getUUID());
        return wobbleState != null ? wobbleState.reversalEased : ease(spaceship.getReverseLevel());
    }
    public static Matrix4f pod(List<Matrix4f> bones, ShipLook look) {
        Integer podIndex = POD_INDEXES.get(look.shardLocation());
        if(podIndex == null){
            GLBSoulBuffer buffer = find(look);

            if(buffer == null || look.podBoneName() == null || buffer.getModelData().boneNameToIndex == null) {
                return null;
            }

            Object found = buffer.getModelData().boneNameToIndex.get(look.podBoneName());

            if (!(found instanceof Integer boneIndex)) return null;
            podIndex = boneIndex;
            POD_INDEXES.put(look.shardLocation(), podIndex);
        }
        return podIndex < bones.size() ? bones.get(podIndex) : null;
    }


    public static void clear(){
        STATES.clear();
        POD_INDEXES.clear();
    }

    private static float ease(float yeetedValue) {
        return yeetedValue * yeetedValue * (3.0F - 2.0F * yeetedValue);
    }

    public static List<Matrix4f> rest() {
        if(rest == null){
            rest = new ArrayList<>(BONES);

            for(int i = 0; i < BONES; i++){
                rest.add(new Matrix4f());
            }
        }

        return rest;
    }
    private static GLBSoulBuffer find(ShipLook look) {
        SoulBuffer buffer = ShardBufferStorage.get(look.shardLocation());

        if(!(buffer instanceof GLBSoulBuffer glb) || glb.getAnimationCount() <= REVERSAL) {
            return null;
        }

        ModelData shipModelData = glb.getModelData();
        return shipModelData != null && shipModelData.hasBones() && shipModelData.rootNode != null ? glb : null;
    }


    private static final class WobbleState {

        private final GLBSoulBuffer buffer;
        private final SkeletalAnimator reversal;
        private final SkeletalAnimator cabin;
        private final SkeletalAnimator landing;
        private final float reversalDuration;
        private final float cabinDuration;
        private final float landingDuration;
        private final SkeletalAnimator leftUpDown;
        private final SkeletalAnimator leftLeftRight;
        private final SkeletalAnimator rightUpDown;
        private final SkeletalAnimator rightBrake;
        private final SkeletalAnimator rightLeftRight;

        private boolean started;
        private long tick;
        private int emptyTicks;
        private int seatedTicks;
        private boolean wasAimed;
        private float reversalPrevious;
        private float reversalCurrent;
        private float cabinPrevious;
        private float cabinCurrent;
        private float lastReversal = Float.NaN;
        private float lastCabin = Float.NaN;
        private int lastCabinIndex = -1;
        private float lastLanding = Float.NaN;
        private float landingPrevious;
        private float landingCurrent;
        private float landingEased;
        private float reversalEased;
        private float pitchPrevious;
        private float pitchCurrent;
        private float yawPrevious;
        private float yawCurrent;
        private float rollPrevious;
        private float rollCurrent;
        private float seatPrevious;
        private float seatCurrent;
        private boolean braking;
        private float throttlePrevious;
        private float throttleCurrent;
        private float hyperPrevious;
        private float hyperCurrent;
        private float lastLeftUpDown=Float.NaN;
        private float lastLeftLeftRight = Float.NaN;
        private float lastRightUpDown = Float.NaN;
        private float lastRightBrake = Float.NaN;
        private float lastRightLeftRight = Float.NaN;
        private List<Matrix4f> leftUpDownMatrices;
        private List<Matrix4f> leftLeftRightMatrices;
        private List<Matrix4f> rightUpDownMatrices;
        private List<Matrix4f> rightBrakeMatrices;
        private List<Matrix4f> rightLeftRightMatrices;
        private List<Matrix4f> reversalMatrices;
        private List<Matrix4f> cabinMatrices;
        private List<Matrix4f> landingMatrices;
        private List<Matrix4f> matrices;
        private WobbleState(GLBSoulBuffer buffer, SkeletalAnimator reversal, SkeletalAnimator cabin,SkeletalAnimator landing,
                      float reversalDuration, float cabinDuration, float landingDuration,
                      SkeletalAnimator leftUpDown, SkeletalAnimator leftLeftRight,
                      SkeletalAnimator rightUpDown, SkeletalAnimator rightBrake,
                      SkeletalAnimator rightLeftRight) {
            this.buffer = buffer;
            this.reversal = reversal;
            this.cabin = cabin;
            this.landing = landing;
            this.reversalDuration = reversalDuration;
            this.cabinDuration = cabinDuration;
            this.landingDuration = landingDuration;
            this.leftUpDown = leftUpDown;
            this.leftLeftRight = leftLeftRight;
            this.rightUpDown = rightUpDown;
            this.rightBrake = rightBrake;
            this.rightLeftRight = rightLeftRight;
        }

        static WobbleState create(GLBSoulBuffer buffer) {
            ModelData source= buffer.getModelData();
            boolean hasSticks = source.animations.length > RIGHT_BRAKE;

            return new WobbleState(
                    buffer,
                    animator(buffer, source),
                    animator(buffer, source),
                    animator(buffer, source),
                    duration(source.animations[REVERSAL]),
                    duration(source.animations[CABIN]),
                    duration(source.animations[LANDING]),
                    hasSticks ? animator(buffer, source) : null,
                    hasSticks ? animator(buffer, source) : null,
                    hasSticks ? animator(buffer, source) : null,
                    hasSticks ? animator(buffer, source) : null,
                    hasSticks ? animator(buffer, source) : null
            );
        }

        private static SkeletalAnimator animator(GLBSoulBuffer buffer, ModelData source){
            ModelData own = new ModelData();

            own.animations = source.animations;
            own.rootNode = source.rootNode;
            own.boneNameToIndex = source.boneNameToIndex;
            own.bones = new SkeletalBone[source.bones.length];

            for(int i = 0; i < source.bones.length; i++){
                SkeletalBone bone = source.bones[i];
                own.bones[i] = new SkeletalBone(bone.getName(), bone.getOffsetMatrix());
            }

            SkeletalAnimator animator = new SkeletalAnimator(own, buffer.getMaxBones());
            animator.setLoop(false);
            animator.setAnimationSpeed(1.0F);
            return animator;
        }

        private static float duration(AIAnimation animation) {
            float ticks = animation.mTicksPerSecond() != 0 ? (float)animation.mTicksPerSecond() : DEFAULT_TICKS_PER_SECOND;
            return (float) animation.mDuration() / ticks;
        }

        List<Matrix4f> pose(float reverseLevel, float landingLevel, boolean occupied, boolean aimedAt, float pitch, float yaw, float roll, float throttle, float hyper,
                            long gameTime, float partialTick) {
            if(!started) {
                started=true;
                emptyTicks = occupied || aimedAt ? 0 : CABIN_CLOSE_TICKS;
                seatedTicks = occupied ? CABIN_SEAT_TICKS : 0;
                wasAimed = aimedAt;
                reversalPrevious = reverseLevel;
                reversalCurrent = reverseLevel;
                cabinPrevious = cabinTarget(occupied);
                cabinCurrent = cabinPrevious;
                landingPrevious = landingLevel;
                landingCurrent = landingLevel;
                pitchPrevious = pitch;
                pitchCurrent = pitch;
                yawPrevious = yaw;
                yawCurrent = yaw;
                rollPrevious = roll;
                rollCurrent = roll;
                seatPrevious = occupied ? 1.0F : 0.0F;
                seatCurrent = seatPrevious;
                throttlePrevious = throttle;
                throttleCurrent = throttle;
                hyperPrevious = hyper;
                hyperCurrent = hyper;
                tick =gameTime;
            } else if(gameTime != tick) {
                if(occupied || aimedAt && !wasAimed){
                    emptyTicks = 0;
                } else if(emptyTicks < CABIN_CLOSE_TICKS) emptyTicks++;

                seatedTicks = occupied ? seatedTicks + 1 : 0;
                wasAimed = aimedAt;

                reversalPrevious = reversalCurrent;
                reversalCurrent = reverseLevel;
                cabinPrevious = cabinCurrent;
                float cabinGoal= cabinTarget(occupied);
                cabinCurrent = Mth.approach(cabinCurrent, cabinGoal, cabinGoal > cabinCurrent ? CABIN_OPEN_STEP : CABIN_CLOSE_STEP);
                landingPrevious = landingCurrent;
                landingCurrent = landingLevel;
                pitchPrevious = pitchCurrent;
                pitchCurrent += (Mth.clamp(pitch, -1.0F, 1.0F) - pitchCurrent) * STICK_FOLLOW;
                yawPrevious = yawCurrent;
                yawCurrent += (Mth.clamp(yaw, -1.0F, 1.0F) - yawCurrent) * STICK_FOLLOW;
                rollPrevious= rollCurrent;
                rollCurrent += (Mth.clamp(roll, -1.0F, 1.0F) - rollCurrent) * STICK_FOLLOW;
                seatPrevious= seatCurrent;
                seatCurrent = Mth.approach(seatCurrent, occupied ? 1.0F : 0.0F, STICK_SEAT_STEP);
                throttlePrevious = throttleCurrent;
                throttleCurrent += (throttle-throttleCurrent)*STICK_FOLLOW;
                hyperPrevious=hyperCurrent;
                hyperCurrent += (hyper - hyperCurrent) * STICK_FOLLOW;
                tick = gameTime;
            }

            float reversalSmoothed = Mth.clamp(Mth.lerp(partialTick, reversalPrevious, reversalCurrent), 0.0F, 1.0F);
            reversalEased = ease(reversalSmoothed);
            float reversalTime = reversalEased*reversalDuration;
            float cabinSmoothed = Mth.clamp(Mth.lerp(partialTick, cabinPrevious, cabinCurrent), 0.0F, 1.0F);
            float cabinTime = ease(cabinSmoothed) * cabinDuration;

            float landingSmoothed = Mth.clamp(Mth.lerp(partialTick, landingPrevious, landingCurrent), 0.0F, 1.0F);
            landingEased = ease(landingSmoothed);
            float landingTime=landingEased*landingDuration;
            int cabinIndex = landingCurrent >= LANDED_FULL && landingPrevious >= LANDED_FULL ? CABIN_LANDED : CABIN;
            boolean changed = matrices == null;
            if (changed || Math.abs(reversalTime - lastReversal) > EPSILON) {
                reversal.stop();
                reversal.playAnimation(REVERSAL);
                reversal.update(reversalTime);
                reversalMatrices = reversal.getBoneMatrices();
                lastReversal = reversalTime;
                changed=true;
            }

            if(matrices == null || cabinIndex != lastCabinIndex || Math.abs(cabinTime - lastCabin) > EPSILON) {
                cabin.stop();
                cabin.playAnimation(cabinIndex);
                cabin.update(cabinTime);
                cabinMatrices = cabin.getBoneMatrices();
                lastCabin=cabinTime;
                lastCabinIndex = cabinIndex;
                changed = true;
            }
            if (matrices == null || Math.abs(landingTime - lastLanding) > EPSILON) {
                landing.stop();
                landing.playAnimation(LANDING);
                landing.update(landingTime);
                landingMatrices = landing.getBoneMatrices();
                lastLanding= landingTime;
                changed = true;
            }

            if (leftUpDown != null) {
                float stickPitch = Mth.lerp(partialTick, pitchPrevious, pitchCurrent);
                float stickYaw = Mth.lerp(partialTick, yawPrevious, yawCurrent);
                float stickRoll = Mth.lerp(partialTick, rollPrevious, rollCurrent);
                float seat = ease(Mth.clamp(Mth.lerp(partialTick, seatPrevious, seatCurrent), 0.0F, 1.0F));
                float stickThrottle= Mth.lerp(partialTick, throttlePrevious, throttleCurrent);
                float stickHyperLevel = Mth.lerp(partialTick, hyperPrevious, hyperCurrent);
                float brake = Mth.clamp(reversalSmoothed, 0.0F, 1.0F);

                float travelTime = STICK_START_TIME + (STICK_HALF_TIME - STICK_START_TIME) * Mth.clamp(stickThrottle, 0.0F, 1.0F)
                        + (STICK_TOP_TIME - STICK_HALF_TIME)*Mth.clamp(stickHyperLevel, 0.0F, 1.0F);
                float raise = ease(Mth.clamp(brake / BRAKE_RAISE, 0.0F, 1.0F));

                float pitchReach =stickPitch < 0.0F
                        ? (STICK_HALF_TIME - STICK_START_TIME) * STICK_BACK_REACH*stickPitch
                        : (STICK_TOP_TIME - STICK_HALF_TIME)*STICK_FORWARD_REACH*stickPitch;
                float leftUpDownTime = STICK_START_TIME + seat * (STICK_HALF_TIME - STICK_START_TIME + pitchReach);
                float leftLeftRightTime = STICK_SIDE_CENTRE - STICK_SIDE_TIME * STICK_SIDE_REACH * stickYaw;
                float rightLeftRightTime = STICK_SIDE_CENTRE - STICK_SIDE_TIME*STICK_SIDE_REACH * stickRoll;
                float rightUpDownTime = Mth.lerp(raise, travelTime, STICK_TOP_TIME);
                float rightBrakeTime = Mth.clamp((brake - BRAKE_RAISE) / (1.0F-BRAKE_RAISE), 0.0F, 1.0F) * BRAKE_END_TIME;

                if(braking != brake > BRAKE_RAISE) {
                    braking = !braking;
                    changed = true;
                }

                if (matrices == null || Math.abs(leftUpDownTime - lastLeftUpDown) > EPSILON){
                    leftUpDown.stop();
                    leftUpDown.playAnimation(LEFT_UP_DOWN);
                    leftUpDown.update(leftUpDownTime);
                    leftUpDownMatrices = leftUpDown.getBoneMatrices();
                    lastLeftUpDown = leftUpDownTime;
                    changed = true;
                }

                if(matrices == null || Math.abs(leftLeftRightTime - lastLeftLeftRight) > EPSILON) {
                    leftLeftRight.stop();
                    leftLeftRight.playAnimation(LEFT_LEFT_RIGHT);
                    leftLeftRight.update(leftLeftRightTime);
                    leftLeftRightMatrices = leftLeftRight.getBoneMatrices();
                    lastLeftLeftRight = leftLeftRightTime;
                    changed = true;
                }
                if(matrices == null || Math.abs(rightUpDownTime - lastRightUpDown) > EPSILON) {
                    rightUpDown.stop();
                    rightUpDown.playAnimation(RIGHT_UP_DOWN);
                    rightUpDown.update(rightUpDownTime);
                    rightUpDownMatrices = rightUpDown.getBoneMatrices();
                    lastRightUpDown = rightUpDownTime;
                    changed = true;
                }
                if(matrices == null || Math.abs(rightLeftRightTime - lastRightLeftRight) > EPSILON){
                    rightLeftRight.stop();
                    rightLeftRight.playAnimation(RIGHT_LEFT_RIGHT);
                    rightLeftRight.update(rightLeftRightTime);
                    rightLeftRightMatrices = rightLeftRight.getBoneMatrices();
                    lastRightLeftRight = rightLeftRightTime;
                    changed = true;
                }
                if(matrices == null || Math.abs(rightBrakeTime - lastRightBrake) > EPSILON){
                    rightBrake.stop();
                    rightBrake.playAnimation(RIGHT_BRAKE);
                    rightBrake.update(rightBrakeTime);
                    rightBrakeMatrices = rightBrake.getBoneMatrices();
                    lastRightBrake = rightBrakeTime;
                    changed = true;
                }
            }

            if(changed) {
                merge();
            }
            return matrices;
        }

        private float cabinTarget(boolean occupied){
            if (occupied) {
                return seatedTicks < CABIN_SEAT_TICKS ? 1.0F : 0.0F;
            }

            return emptyTicks < CABIN_CLOSE_TICKS ? 1.0F : 0.0F;
        }
        private void merge() {
            int size = Math.max(reversalMatrices.size(), cabinMatrices.size());

            if (matrices == null || matrices.size() != size) {
                matrices = new ArrayList<>(size);

                for (int i = 0; i < size; i++) {
                    matrices.add(new Matrix4f());
                }
            }
            for(int i = 0; i < size; i++){
                Matrix4f merged = matrices.get(i);
                Matrix4f cabinBone = i < cabinMatrices.size() ? cabinMatrices.get(i) : null;
                Matrix4f reversalBone = i < reversalMatrices.size() ? reversalMatrices.get(i) : null;
                Matrix4f landingBone = landingMatrices != null && i < landingMatrices.size() ? landingMatrices.get(i) : null;

                // cabin wins, then landing, then reversal. sticks fill whats still identity
                if (cabinBone != null && !cabinBone.equals(IDENTITY, EPSILON)) {
                    merged.set(cabinBone);
                } else if(landingBone != null && !landingBone.equals(IDENTITY, EPSILON)) {
                    merged.set(landingBone);
                } else if(reversalBone != null) {
                    merged.set(reversalBone);
                } else {
                    merged.identity();
                }

                if(leftUpDown != null && merged.equals(IDENTITY, EPSILON)){
                    Matrix4f stick = stick(i);

                    if(stick != null) {
                        merged.set(stick);
                    }
                }
            }
        }

        private Matrix4f stick(int animationPartIndex) {
            Matrix4f upDown = moving(leftUpDownMatrices, animationPartIndex);
            Matrix4f leftRight =moving(leftLeftRightMatrices, animationPartIndex);

            if (upDown != null || leftRight != null){
                SCRATCH.set(upDown != null ? upDown : IDENTITY);

                if(leftRight != null) SCRATCH.mulLocal(leftRight);

                return SCRATCH;
            }

            Matrix4f lever = moving(braking ? rightBrakeMatrices : rightUpDownMatrices, animationPartIndex);
            Matrix4f roll = moving(rightLeftRightMatrices, animationPartIndex);


            if (lever == null && roll == null) return null;

            SCRATCH.set(lever != null ? lever : IDENTITY);

            if(roll != null){
                SCRATCH.mulLocal(roll);
            }

            return SCRATCH;
        }

        private static Matrix4f moving(List<Matrix4f> partMatrices, int animationPartIndex){
            if (partMatrices == null || animationPartIndex >= partMatrices.size()) return null;

            Matrix4f matrix = partMatrices.get(animationPartIndex);
            return matrix.equals(IDENTITY, EPSILON) ? null : matrix;
        }
    }
}
