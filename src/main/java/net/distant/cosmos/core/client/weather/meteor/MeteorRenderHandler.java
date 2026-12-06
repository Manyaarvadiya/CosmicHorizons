package net.distant.cosmos.core.client.weather.meteor;

import net.distant.cosmos.core.client.render.weather.MeteorRenderer;
import net.distant.cosmos.core.client.weather.meteor.MeteorEntityRegistry.MeteorRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(Dist.CLIENT)
// draws the meteors from the registry
public class MeteorRenderHandler {

    private static final Vec3 NO_ROTATION  = Vec3.ZERO;
    private static final Vec3 SCALE = new Vec3(1.0, 1.0, 1.0);

    // camera data captured at the particle stage, used when render is called later
    private static final Matrix4f viewMatrix = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static float partialTick;
    private static boolean captured;

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if(event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;

        viewMatrix.set(event.getPoseStack().last().pose());
        projection.set(event.getProjectionMatrix());
        camera = event.getCamera().getPosition();
        partialTick = event.getPartialTick();
        captured = true;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event){
        if (event.phase == TickEvent.Phase.END) MeteorEntityRegistry.tick();
    }

    // not an event, gets called from somewhere else later in the frame. thats why the camera stuff is captured above
    // captured goes back to false so each captured frame is drawn once
    public static void render() {
        if (!captured) return;
        captured = false;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;

        var meteors = MeteorEntityRegistry.activeMeteors();
        if (meteors.isEmpty()) return;

        long time = MeteorEntityRegistry.clientTime();

        for (MeteorRenderData meteor : meteors) {
            double[] meteorPos = meteor.position(time, partialTick);
            // meteors with an atmosphere heat up the lower they get
            float velocity = meteor.atmosphere ? meteor.progress(meteorPos[1]) : 0f;

            // new matrix copies cuz the renderer may change them
            // allocates a lot per frame, ok while there are only a couple of meteors
            MeteorRenderer.render(
                    meteor.type,
                    new Vec3(meteorPos[0] - camera.x, meteorPos[1] - camera.y, meteorPos[2] - camera.z),
                    NO_ROTATION,
                    SCALE,
                    new Matrix4f(viewMatrix),
                    new Matrix4f(projection),
                    velocity,
                    new Vector3f(meteor.dirX, meteor.dirY, meteor.dirZ));
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        MeteorEntityRegistry.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        MeteorEntityRegistry.clear();
    }
}
