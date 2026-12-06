package net.distant.cosmos.mixins.client.suit.camera;

import net.distant.cosmos.core.client.camera.CameraBlend;
import net.distant.cosmos.core.client.camera.CameraFrame;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.client.camera.ShipCameraLag;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Unique
    private static final double COSMOS$CLIP_MARGIN = 0.2D;

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    @Final
    private Vector3f forwards;

    @Shadow
    @Final
    private Vector3f up;

    @Shadow
    @Final
    private Vector3f left;

    @Shadow
    private boolean detached;

    @Unique
    private float cosmos$partialTick;

    @Shadow
    protected abstract void setPosition(double xValue, double yValue, double zValue);


    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    public abstract Entity getEntity();

    @Inject(method = "setup", at = @At("HEAD"), require = 0)
    private void cosmos$capturePartialTick(BlockGetter blockReaderLevel, Entity entity, boolean detached, boolean mirrored,
                                           float partialTick, CallbackInfo callbackInfo) {
        this.cosmos$partialTick = partialTick;
    }

    @Inject(method = "setAnglesInternal", at = @At("TAIL"), require = 0, remap = false)
    private void cosmos$keepRotation(float yawDegrees, float pitchDegrees, CallbackInfo callbackInfo) {
        if (!(this.getEntity() instanceof Player player)) return;
        boolean mirrored = this.detached && Minecraft.getInstance().options.getCameraType().isMirrored();
        Quaternionf viewRotation = this.cosmos$viewRotation(player, this.cosmos$partialTick, mirrored);
        if (viewRotation != null){
            this.cosmos$applyRotation(viewRotation);
        }
    }

    @Inject(method = "setup", at = @At("TAIL"), require = 0)
    private void cosmos$setup(BlockGetter blockReaderLevel, Entity entity, boolean detached, boolean mirrored,
                              float partialTick, CallbackInfo callbackInfo) {
        if(!(entity instanceof Player player)) return;
        if (!detached) {
            this.cosmos$firstPerson(player, partialTick);
        }

        Vec3 frozenPosition = CameraFrame.heldPosition(player, partialTick);

        if (frozenPosition != null) {
            this.setPosition(frozenPosition.x, frozenPosition.y, frozenPosition.z);
        } else if(!mirrored) {
            Spaceship ridingShip = SpaceshipRider.shipOf(player);

            if (ridingShip != null) {
                ShipHandoff.rememberOffset(this.getPosition().subtract(ridingShip.getPosition(partialTick)));
                ShipHandoff.rememberMotion(ridingShip.getDeltaMovement());
                //now remembers the look too so it wont randomly decide to twerk you into looking the opposite side
                ShipHandoff.rememberLook(player.getViewYRot(partialTick), player.getViewXRot(partialTick));
            }
        }
        Vec3 position = this.getPosition();
        Vec3 blended = CameraBlend.position(CameraFrame.kindOf(player), position);

        if (blended != position){
            this.setPosition(blended.x, blended.y, blended.z);
        }
    }

    @Unique
    private void cosmos$firstPerson(Player player, float partialTick) {
        if(SpaceSuitMovement.isViewActive(player)) {
            this.cosmos$applyRotation(this.cosmos$viewRotation(player, partialTick, false));
            this.cosmos$applyOffset(player, partialTick);
            this.cosmos$clipToBody(player);
            return;
        }

        Spaceship spaceship = SpaceshipRider.shipOf(player);
        if (spaceship != null) {
            this.cosmos$applyRotation(this.cosmos$viewRotation(player, partialTick, false));
            this.cosmos$shift(SpaceshipRider.eyeOffset(player, spaceship, partialTick));
            return;
        }

        this.cosmos$applyBlended(player, partialTick, false);
    }

    @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"), require=0)
    private void cosmos$detached(BlockGetter blockReaderLevel, Entity entity, boolean detached, boolean mirrored,
                                 float partialTick, CallbackInfo callbackInfo) {
        if(!(entity instanceof Player player)) {
            return;
        }
        if (SpaceSuitMovement.isViewActive(player)) {
            this.cosmos$applyRotation(this.cosmos$viewRotation(player, partialTick, mirrored));
            this.cosmos$applyOffset(player, partialTick);
            return;
        }

        Spaceship spaceship = SpaceshipRider.shipOf(player);
        if (spaceship != null) {
            this.cosmos$applyRotation(this.cosmos$viewRotation(player, partialTick, mirrored));
            this.cosmos$shift(SpaceshipRider.eyeOffset(player, spaceship, partialTick));
            this.cosmos$shift(ShipCameraLag.drift());
            return;
        }

        this.cosmos$applyBlended(player, partialTick, mirrored);
    }

    @Unique
    private void cosmos$applyBlended(Player player, float partialTick, boolean mirrored) {
        Quaternionf viewRotation = this.cosmos$viewRotation(player, partialTick, mirrored);

        if (viewRotation != null){
            this.cosmos$applyRotation(viewRotation);
        }
    }

    @ModifyConstant(method = "setup", constant = @Constant(doubleValue = 4.0D), require = 0)
    private double cosmos$thirdPersonDistance(double distance) {
        if (this.getEntity() instanceof Player player && SpaceshipRider.shipOf(player) != null) {
            return ShipCameraLag.distance();
        }

        return distance;
    }

    @Unique
    private Quaternionf cosmos$viewRotation(Player player, float partialTick, boolean mirrored){
        return CameraFrame.viewRotation(player, partialTick, mirrored);
    }

    @Unique
    private void cosmos$applyOffset(Player player, float partialTick){
        this.cosmos$shift(SpaceSuitGeometry.getHeadOffset(player, partialTick));
    }

    @Unique
    private void cosmos$shift(Vec3 cameraOffset) {
        Vec3 position = this.getPosition();
        this.setPosition(position.x + cameraOffset.x, position.y + cameraOffset.y, position.z + cameraOffset.z);
    }

    @Unique
    private void cosmos$clipToBody(Player player) {
        Vec3 cameraPosition = this.getPosition();
        Vec3 bodyCenter=SpaceSuitGeometry.getBodyBox(player).getCenter();
        Vec3 bodyToCamera = cameraPosition.subtract(bodyCenter);
        double pathLength = bodyToCamera.length();

        if (pathLength < 1.0E-4D) {
            return;
        }

        double clearDistance = pathLength;

        // 8 rays from the corners of a small cube and not just 1, one ray let the camera squeeze through block edges and thats ugly as hell
        for (int i = 0; i < 8; i++){
            Vec3 cornerOffset = new Vec3(i & 1, i >> 1 & 1, i >> 2 & 1)
                    .scale(2.0D)
                    .subtract(1.0D, 1.0D, 1.0D)
                    .scale(COSMOS$CLIP_MARGIN);
            Vec3 cornerOrigin = bodyCenter.add(cornerOffset);
            BlockHitResult hitResult = player.level().clip(new ClipContext(
                    cornerOrigin,
                    cameraPosition.add(cornerOffset),
                    ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE,
                    player
            ));

            if (hitResult.getType() == HitResult.Type.MISS || hitResult.isInside()) {
                continue;
            }

            clearDistance = Math.min(clearDistance, hitResult.getLocation().distanceTo(cornerOrigin));
        }

        if (clearDistance >= pathLength) return;

        Vec3 clipped = bodyCenter.add(bodyToCamera.scale(clearDistance / pathLength));
        this.setPosition(clipped.x, clipped.y, clipped.z);
    }

    @Unique
    private void cosmos$applyRotation(Quaternionf viewRotation) {
        this.rotation.set(viewRotation).rotateY(Mth.PI);
        new Vector3f(0.0F, 0.0F, 1.0F).rotate(this.rotation, this.forwards);
        new Vector3f(0.0F, 1.0F, 0.0F).rotate(this.rotation, this.up);
        new Vector3f(1.0F, 0.0F, 0.0F).rotate(this.rotation, this.left);
    }
}
