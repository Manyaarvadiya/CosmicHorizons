package net.distant.cosmos.api.universe.render;

import com.mojang.blaze3d.platform.Window;
import net.distant.cosmos.CosmosCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.soul.shade.api.events.ShadeRenderEvent;
import net.soul.shade.api.manager.SoulProjectionMatrixManager;
import net.soul.shade.api.utils.ShaderUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class CosmosEngine {

    private static final SoulProjectionMatrixManager PROJECTION = SoulProjectionMatrixManager.builder() // infinite far plane so far away bodies dont get clipped
            .nearPlane(0.05f)
            .farPlane(Float.POSITIVE_INFINITY)
            .includeBobbing(true)
            .build();

    private static final List<CosmosRenderer> renderers = new ArrayList<>(); // everything that gets the render callbacks
    private static final RenderData frameRenderData = new RenderData();
    private static boolean initFired = false; // onInit only fires once, on the first render tick

    public static void register(CosmosRenderer renderer) {
        renderers.add(renderer);
    }

    public static void register(CosmosRenderer... renderersToAdd){
        for(CosmosRenderer renderer : renderersToAdd) renderers.add(renderer);
    }

    public static void unregister(CosmosRenderer renderer) {
        renderers.remove(renderer);
    }

    public static void unregister(CosmosRenderer... renderersToRemove) {
        for(CosmosRenderer renderer : renderersToRemove) renderers.remove(renderer);
    }

    public static void unregisterAll() {
        renderers.clear();
    }

    private static void each(Consumer<CosmosRenderer> action) {
        for(CosmosRenderer renderer : renderers) action.accept(renderer);
    }

    public static RenderData getData() {
        return frameRenderData;
    }

    public static void fireReload() {
        each(renderer -> renderer.onReload(frameRenderData));
    }

    public static void fireEdit() {
        each(renderer -> renderer.onEdit(frameRenderData));
    }

    @SubscribeEvent
    public static void onRenderTick(ShadeRenderEvent.RenderTick event) {
        if (event.isStart()){
            if(!initFired){
                each(renderer -> renderer.onInit(frameRenderData));
                initFired =true;
            }
            each(renderer -> renderer.renderTickStart(frameRenderData));
        } else {
            each(renderer -> renderer.renderTickEnd(frameRenderData));
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(ShadeRenderEvent.Level event){
        if (ShaderCompat.isRenderingShadowPass()) return;
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        ShadeRenderEvent.Level.Stage stage = event.getStage();

        if(stage == ShadeRenderEvent.Level.Stage.AFTER_SKY) {
            captureFrame(event, player);
        }

        switch(stage) {
            case AFTER_SKY -> each(renderer -> renderer.afterSky(frameRenderData));
            case AFTER_SOLID_BLOCKS -> each(renderer -> renderer.afterSolidBlocks(frameRenderData));
            case AFTER_CUTOUT_MIPPED_BLOCKS -> each(renderer -> renderer.afterCutoutMippedBlocks(frameRenderData));
            case AFTER_CUTOUT_BLOCKS -> each(renderer -> renderer.afterCutoutBlocks(frameRenderData));
            case AFTER_ENTITIES -> each(renderer -> renderer.afterEntities(frameRenderData));
            case AFTER_BLOCK_ENTITIES -> each(renderer -> renderer.afterBlockEntities(frameRenderData));
            case AFTER_TRANSLUCENT_BLOCKS -> each(renderer -> renderer.afterTranslucentBlocks(frameRenderData));
            case AFTER_TRIPWIRE_BLOCKS -> each(renderer -> renderer.afterTripwireBlocks(frameRenderData));
            case AFTER_PARTICLES -> each(renderer -> renderer.afterParticles(frameRenderData));
            case AFTER_WEATHER -> each(renderer -> renderer.afterWeather(frameRenderData));
            case AFTER_LEVEL -> each(renderer -> renderer.afterLevel(frameRenderData));
        }
    }

    @SubscribeEvent
    public static void onRenderGui(ShadeRenderEvent.Gui event) {
        if(event.isPost()) {
            each(renderer -> renderer.afterGui(frameRenderData, event.getGuiGraphics()));
        } else {
            each(renderer -> renderer.beforeGui(frameRenderData, event.getGuiGraphics()));
        }
    }

    @SubscribeEvent
    public static void onPreRenderLivingEntity(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        each(renderer -> renderer.onPreRenderLivingEntity(frameRenderData, event.getPoseStack()));
    }


    @SubscribeEvent
    public static void onPostRenderLivingEntity(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        each(renderer -> renderer.onPostRenderLivingEntity(frameRenderData, event.getPoseStack()));
    }

    // fills the shared data once per frame, right after the sky
    private static void captureFrame(ShadeRenderEvent.Level event, net.minecraft.client.player.LocalPlayer player) {
        frameRenderData.partialTick = event.getPartialTick();
        frameRenderData.dimensionId = player.level().dimension().location().toString();

        frameRenderData.namespace = CosmosCompat.getActiveNamespace();
        frameRenderData.fov =ShaderUtils.getFov();
        frameRenderData.renderDistance = ShaderUtils.getRenderDistance();

        Window window = Minecraft.getInstance().getWindow();
        frameRenderData.screenDimensions.set(window.getWidth(), window.getHeight());
        frameRenderData.aspectRatio = (float) window.getWidth() / (float) window.getHeight();


        frameRenderData.playerPosition.set(player.position().toVector3f());
        Vec3 camPos = event.getCamera().getPosition();
        frameRenderData.cameraPositionD.set(camPos.x, camPos.y, camPos.z);
        frameRenderData.cameraPosition.set(camPos.toVector3f());

        frameRenderData.projMat = PROJECTION.getMatrix(event.getPartialTick());
        frameRenderData.projMatNormal = event.getProjectionMatrix();
        frameRenderData.viewMatNoTranslation.set(event.getPoseStack().last().pose());
        // full view matrix with the camera translation added back
        frameRenderData.viewMat.set(frameRenderData.viewMatNoTranslation).translate((float) -camPos.x, (float) -camPos.y, (float) -camPos.z);
    }
}