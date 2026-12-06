package net.distant.cosmos.core.client.camera;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.client.body.SpaceSuitBodyControl;
import net.distant.cosmos.core.client.body.SpaceSuitBodyResolver;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.distant.cosmos.core.client.render.suit.SpaceSuitMenuState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class SpaceSuitCameraEvents {
    private static final float LOOK_SMOOTHING = 0.4F;

    private static final float ROLL_SMOOTHING = 0.75F;
    private static final float ROLL_INERTIA = 0.5F;

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent event){
        if(event.phase != TickEvent.Phase.START) return;
        SpaceSuitMenuState.setRendering(false);
        Minecraft minecraft = Minecraft.getInstance();

        LocalPlayer player = minecraft.player;

        if(player == null){
            SpaceSuitInputState.setViewActive(false);
            SpaceSuitInputState.clearLook();
            return;
        }
        if (player.getVehicle() == null && ShipHandoff.isHolding()) {
            SpaceSuitInputState.setViewActive(false);

            SpaceSuitInputState.clearLook();
            return;
        }
        SpaceSuitInputState.setViewActive(SpaceSuitMovement.isViewActive(player));
        float frameTime = minecraft.getDeltaFrameTime();
        if (!SpaceSuitMovement.isActive(player)){
            SpaceSuitInputState.clearLook();
            if(SpaceSuitInputState.wasActive() && !player.isPassenger()) {
                SpaceSuitBodyControl.beginRelease(player);
            }
            SpaceSuitBodyControl.smoothRelease(player, frameTime);
            return;
        }
        SpaceSuitBodyResolver.BodyState bodyState = SpaceSuitBodyResolver.captureState(player);

        float[] bob = {player.yBob, player.yBobO, player.xBob, player.xBobO};
        boolean swimming = SpaceSuitInputState.isSwimming();
        boolean rolling = SpaceSuitInputState.isRolling();
        float factor = 1.0F - (float) Math.pow(1.0F - (rolling ? ROLL_SMOOTHING : LOOK_SMOOTHING), frameTime);
        float smoothedYawDelta = SpaceSuitInputState.takeYaw(factor);

        float smoothedPitchDelta = SpaceSuitInputState.takePitch(factor);
        float roll = SpaceSuitInputState.stepRoll(rolling ? smoothedYawDelta : 0.0F, (float) Math.pow(ROLL_INERTIA, frameTime));
        if (roll != 0.0F) {
            SpaceSuitBodyControl.rollBody(player, roll);
        }

        if (!rolling) {
            player.setYRot(player.getYRot() + smoothedYawDelta);
            player.yRotO += smoothedYawDelta;
        }
        player.setXRot(Mth.clamp(player.getXRot() + smoothedPitchDelta, -90.0F, 90.0F));
        player.xRotO = Mth.clamp(player.xRotO + smoothedPitchDelta, -90.0F, 90.0F);

        if(!swimming || rolling) SpaceSuitBodyControl.recordLook(player, smoothedYawDelta, rolling ? 0.0F : smoothedPitchDelta);

        if(rolling) {
            float bakedYaw = player.getYRot();
            float bakedPitch = player.getXRot();
            SpaceSuitBodyControl.bakeLook(player, frameTime);
            float yawStep = bakedYaw - player.getYRot();
            float pitchStep = bakedPitch - player.getXRot();
            player.yBob -= yawStep;
            player.yBobO -= yawStep;
            player.xBob -= pitchStep;

            player.xBobO -= pitchStep;
        } else if(swimming) {
            float bakedYaw = player.getYRot();
            SpaceSuitBodyControl.bakeYaw(player);
            player.yBob -= bakedYaw - player.getYRot();
            player.yBobO -= bakedYaw - player.getYRot();
        }

        if(swimming) SpaceSuitBodyControl.alignBody(player, 1.0F);
        SpaceSuitBodyControl.smoothProne(player, frameTime);
        SpaceSuitBodyControl.smoothBody(player, frameTime);

        if (SpaceSuitBodyResolver.resolveBody(player, bodyState)){
            player.yBob = bob[0];
            player.yBobO = bob[1];
            player.xBob = bob[2];
            player.xBobO = bob[3];
        }
    }
    @SubscribeEvent
    public static void screenRenderStart(ScreenEvent.Render.Pre event) {
        SpaceSuitMenuState.setRendering(true);
    }
    @SubscribeEvent
    public static void screenRenderEnd(ScreenEvent.Render.Post event) {
        SpaceSuitMenuState.setRendering(false);
    }
    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SpaceSuitInputState.reset();

        SpaceSuitInputState.setViewActive(false);
        SpaceSuitInputState.clearLook();
        SpaceSuitMenuState.setRendering(false);
    }
    @SubscribeEvent
    public static void renderLevelStage(RenderLevelStageEvent event) {
        if(event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY
                && event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) return;
        Camera camera = event.getCamera();

        if(!(camera.getEntity() instanceof Player player)) return;

        boolean mirrored = camera.isDetached() && Minecraft.getInstance().options.getCameraType().isMirrored();
        Quaternionf billboard = CameraFrame.billboardRotation(player, (float) event.getPartialTick(), mirrored);

        if (billboard == null) return;

        camera.rotation().set(billboard);
    }

    @SubscribeEvent
    public static void computeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Camera camera = event.getCamera();
        if(!(camera.getEntity() instanceof Player player)) return;
        boolean mirrored=camera.isDetached() && Minecraft.getInstance().options.getCameraType().isMirrored();
        Quaternionf viewMatrix = CameraFrame.viewRotation(player, (float) event.getPartialTick(), mirrored);
        if(viewMatrix == null) return;

        CameraFrame.Angles angles = CameraFrame.anglesOf(viewMatrix);
        event.setYaw(angles.yaw());
        event.setPitch(angles.pitch());
        event.setRoll(angles.roll());
    }
}
