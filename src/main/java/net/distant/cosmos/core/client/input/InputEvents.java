package net.distant.cosmos.core.client.input;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.input.ship.ModifySpaceShipInputEvent;
import net.distant.cosmos.core.client.input.ship.SpaceShipInputState;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.distant.cosmos.core.network.ship.SpaceshipInputPacket;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.body.SpaceSuitBodyControl;
import net.distant.cosmos.core.client.body.SpaceSuitFlight;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.distant.cosmos.core.network.suit.SpaceSuitInputPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class InputEvents {

    private static boolean turnHeld;

    @SubscribeEvent
    public static void inputTick(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if(player.getVehicle() instanceof Spaceship spaceship) {
            steerSpaceship(player, spaceship);
            return;
        }

        SpaceShipInputState.leave();
        steerSuit(player, event.getInput());
    }

    private static void steerSpaceship(Player player, Spaceship spaceship) {
        Minecraft minecraft = Minecraft.getInstance();
        Options options = minecraft.options;
        boolean listening = minecraft.screen == null;
        boolean inSpace = SpaceSuitMovement.isInSpace(spaceship.level());
        boolean flight = spaceship.isFlightMode();
        boolean landing = spaceship.getController().isLandingEngaged();

        SpaceShipInputState.board();

        while(CosmosKeybinds.SWIM_MODE.consumeClick()) {
            SpaceShipInputState.toggleFreeLook(player);
        }

        float pitch = listening ? axis(options.keyUp.isDown(), options.keyDown.isDown()) : 0.0F;

        if (landing){
            pitch = -pitch;
        }

        float yaw = listening ? axis(options.keyLeft.isDown(), options.keyRight.isDown()) : 0.0F;
        float roll = 0.0F;

        if(flight) {
            SpaceShipInputState.advance();
            pitch = blend(pitch, SpaceShipInputState.getPitch());
            SpaceShipInputState.recentre(player);
            if(landing){
                roll = yaw;
                yaw = SpaceShipInputState.getRoll();
            } else {
                roll = SpaceShipInputState.getRoll();
            }
        }

        SpaceshipController controller = spaceship.getController();
        controller.setPitchAxis(pitch);
        controller.setYawAxis(yaw);
        controller.setRollAxis(roll);
        controller.setThrottleAxis(listening && CosmosKeybinds.THROTTLE.isDown() ? 1.0F : 0.0F);
        controller.setBrakeAxis(listening && inSpace && CosmosKeybinds.STABILIZE.isDown() ? 1.0F : 0.0F);
        controller.setSuperAxis(listening && inSpace && options.keySprint.isDown() && CosmosKeybinds.THROTTLE.isDown() ? 1.0F : 0.0F);

        boolean turning=listening && inSpace && CosmosKeybinds.STABILIZE.isDown() && options.keySprint.isDown();

        if (turning && !turnHeld) controller.startTurn(spaceship);

        turnHeld = turning;

        MinecraftForge.EVENT_BUS.post(new ModifySpaceShipInputEvent(spaceship, controller));
        CosmosNetworkHandler.INSTANCE.sendToServer(new SpaceshipInputPacket(
                controller.serializeInput(spaceship.getRotations())
        ));
    }

    private static float axis(boolean positive, boolean negative){
        return (positive ? 1.0F : 0.0F) - (negative ? 1.0F : 0.0F);
    }

    private static float blend(float keyInput, float stick) {
        return Mth.clamp(stick + keyInput * (1.0F - Math.min(Math.abs(stick), 1.0F)), -1.0F, 1.0F);
    }

    private static void steerSuit(Player player, Input input) {
        if (!SpaceSuitMovement.isActive(player)) {
            if (SpaceSuitInputState.wasActive()) {
                SpaceSuitBodyControl.beginRelease(player);
                CosmosNetworkHandler.INSTANCE.sendToServer(new SpaceSuitInputPacket(new Quaternionf(), false));
            }
            SpaceSuitInputState.reset();
            return;
        }

        Options options = Minecraft.getInstance().options;
        float forward = (options.keyUp.isDown() ? 1.0F : 0.0F) - (options.keyDown.isDown() ? 1.0F : 0.0F);
        float left = (options.keyLeft.isDown() ? 1.0F : 0.0F) - (options.keyRight.isDown() ? 1.0F : 0.0F);
        float upVector = (options.keyJump.isDown() ? 1.0F : 0.0F) - (options.keyShift.isDown() ? 1.0F : 0.0F);
        if (player.getAbilities().mayfly && SpaceSuitInputState.pollDoubleJump(options.keyJump.isDown())) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }

        while (CosmosKeybinds.SWIM_MODE.consumeClick()) {
            SpaceSuitInputState.setSwimming(!SpaceSuitInputState.isSwimming());
        }

        SpaceSuitInputState.setAxes(forward, left, upVector);
        SpaceSuitInputState.setModifiers(options.keySprint.isDown(), CosmosKeybinds.STABILIZE.isDown());
        SpaceSuitInputState.tick();
        SpaceSuitInputState.setRolling(CosmosKeybinds.ROLL_MODE.isDown());
        SpaceSuitInputState.setActive(true);

        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.jumping = false;
        input.shiftKeyDown = false;

        SpaceSuitBodyControl.steerBody(player);
        SpaceSuitBodyControl.captureBody(player);

        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            SpaceSuitMovement.setSwimming(suitMovement, SpaceSuitInputState.isSwimming(), suitMovement.getBodyRot());
            suitMovement.setThrust(
                    SpaceSuitFlight.getThrust(player, suitMovement, forward, left, upVector),
                    SpaceSuitInputState.isBoosting(),
                    SpaceSuitInputState.isStabilizing()
            );
            CosmosNetworkHandler.INSTANCE.sendToServer(new SpaceSuitInputPacket(
                    SpaceSuitMovement.encodeInput(suitMovement.getBodyRot(), suitMovement.isSwimming()),
                    true,
                    suitMovement.getThrust(),
                    suitMovement.isBoosting(),
                    suitMovement.isStabilizing()
            ));
        });
    }
}
