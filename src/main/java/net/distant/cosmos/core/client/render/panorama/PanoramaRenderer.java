package net.distant.cosmos.core.client.render.panorama;

import com.mojang.blaze3d.platform.Window;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.registry.post.CosmosPostEffect;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.panorama.Panorama;
import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.distant.cosmos.core.client.render.universe.UniverseRenderers;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.ship.ShipRenderer;
import net.distant.cosmos.core.client.render.ship.ThrustRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.soul.shade.api.events.ShadeRenderEvent;
import net.soul.shade.api.shader.effect.SoulPostEffect;
import net.soul.shade.api.storage.shader.post.effect.SoulPostEffectStorage;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.List;

@Mod.EventBusSubscriber(modid = "cosmos", bus= Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class PanoramaRenderer {

    // 90 fov, data.fov further down has to match this, change both or neither
    private static final float FOV_RAD = (float)Math.toRadians(90.0);
    // how far the whole scene tilts following the mouse. tiny on purpose, bigger values felt seasick
    private static final float MAX_PITCH = (float) Math.toRadians(4.0);
    private static final float MAX_YAW = (float) Math.toRadians(6.0);
    private static final float FOLLOW_SPEED = 2.5f;

    private static final float SHIP_ROLL_SCALE = 1.4f;
    private static final float SHIP_PITCH_SCALE = 1.8f;
    // ships get lit by a fake closer star (see shipLightPos), the real one is so far away the light looks flat
    private static final float SHIP_LIGHT_MAX_DIST = 120000f;

    // thrust flame positions, tweaked by eye until the flames sat on the engines. no real numbers behind this
    private static final Vec3 THRUST_LEFT = new Vec3(-16.5, 8, 24);
    private static final Vec3 THRUST_RIGHT = new Vec3(16.5, 8, 24);
    private static final Vec3 THRUST_ROTATION = new Vec3(-90, 0, 0);
    private static final Vec3 THRUST_SCALE = new Vec3(0.98, 2.91, 1.525);

    private static Matrix4f projMat;
    private static Matrix4f viewMat;
    private static int cachedFbWidth = -1;
    private static int cachedFbHeight = -1;

    private static float currentPitch = 0f;
    private static float currentYaw = 0f;

    private static Vec3[] shipLerpedPos = new Vec3[0];

    // so the vignette fade tick below doesnt run before the first scene was drawn
    public static boolean hasRenderedOnce = false;

    public static Matrix4f getProjMat() { return projMat; }
    public static Matrix4f getViewMat() { return viewMat; }


    public static Vec3 getShipPos(int shipIndex) {
        if (shipIndex < 0 || shipIndex >= shipLerpedPos.length) return null;
        return shipLerpedPos[shipIndex];
    }

    // draws the whole title screen scene, from + to are the two scenes it is blending between
    public static void renderScene() {
        Panorama panorama = PanoramaEngine.active();
        if (panorama == null || !panorama.isRenderable()) return;

        Panorama.Scene fromScene = PanoramaEngine.fromScene();
        Panorama.Scene toScene = PanoramaEngine.toScene();
        if(fromScene == null || toScene == null) return;

        Minecraft client = Minecraft.getInstance();
        Window window = client.getWindow();

        int fbWidth = window.getWidth();
        int fbHeight = window.getHeight();
        // only rebuild the projection when the window size changes
        if(fbWidth != cachedFbWidth || fbHeight != cachedFbHeight) {
            cachedFbWidth = fbWidth;
            cachedFbHeight = fbHeight;
            float aspect = (float) fbWidth / (float)fbHeight;
            // system.out.println("aspect: " + aspect);
            // far plane is infinity cuz the bodies are crazy far away
            projMat = new Matrix4f().perspective(FOV_RAD, aspect, 0.05f, Float.POSITIVE_INFINITY);
        }

        float frameDt = PanoramaEngine.tickScenes();
        float sceneBlend = PanoramaEngine.blend();

        hasRenderedOnce = true;

        // everything between the 2 scenes is just a lerp by the blend value
        float baseYaw = lerp(fromScene.baseYawRad, toScene.baseYawRad, sceneBlend);
        float basePitch = lerp(fromScene.basePitchRad, toScene.basePitchRad, sceneBlend);

        if (panorama.star != null){
            panorama.star.model.position.set(lerp(fromScene.starPosition, toScene.starPosition, sceneBlend));
            panorama.star.model.rotation.set(lerp(fromScene.starRotation, toScene.starRotation, sceneBlend));
            panorama.star.model.scale = lerp(fromScene.starScale, toScene.starScale, sceneBlend);
            panorama.star.temperatureK = lerp(fromScene.starTemperatureK, toScene.starTemperatureK, sceneBlend);
            panorama.star.luminosity = lerp(fromScene.starLuminosity, toScene.starLuminosity, sceneBlend);
        }


        if (panorama.planet != null) {
            panorama.planet.model.position.set(lerp(fromScene.planetPosition, toScene.planetPosition, sceneBlend));
            panorama.planet.model.rotation.set(lerp(fromScene.planetRotation, toScene.planetRotation, sceneBlend));
            panorama.planet.model.scale = lerp(fromScene.planetScale, toScene.planetScale, sceneBlend);

            List<Ring> planetRings = panorama.planet.rings;
            int ringCount = Math.min(planetRings.size(), Math.max(fromScene.ringCount(), toScene.ringCount()));
            for (int i = 0; i < ringCount; i++) {
                Ring ring = planetRings.get(i);
                ring.rotation.set(panorama.planet.model.rotation);
                Vector2f fromScale = fromScene.ringScale(i);
                Vector2f toScale = toScene.ringScale(i);
                ring.scale.set(lerp(fromScale.x, toScale.x, sceneBlend), lerp(fromScale.y, toScale.y, sceneBlend));

                int fromCount = fromScene.ringParticleCount(i);
                int toCount = toScene.ringParticleCount(i);
                // ring particle counts differ per scene so use the bigger one and fade the missing ones with presence. rings popped in and out before i did this
                int maxParticles = Math.max(fromCount, toCount);
                ring.particleCount = maxParticles;
                float presence = maxParticles <= 0 ? 0f : lerp(fromCount / (float) maxParticles, toCount / (float)maxParticles, sceneBlend);
                BodyRenderers.PLANET.setRingPresence(ring, presence);
            }
        }

        double mouseX = client.mouseHandler.xpos();
        double mouseY = client.mouseHandler.ypos();
        // mouse to -1..1. isFinite checks are there cuz it gave me NaN once when the window was minimized
        float normX = (float)((mouseX / window.getScreenWidth()) * 2.0 - 1.0);
        float normY = (float) ((mouseY / window.getScreenHeight()) * 2.0 - 1.0);
        normX = Float.isFinite(normX) ? Mth.clamp(normX, -1f, 1f) : 0f;
        normY = Float.isFinite(normY) ? Mth.clamp(normY, -1f, 1f) : 0f;

        float tgtPitch = normY * MAX_PITCH;
        float targetYaw = normX * MAX_YAW;
        // exponential follow, same formula as the entity light smoothing, framerate independant. got it from a gamedev thread
        float followAlpha = 1f - (float) Math.exp(-FOLLOW_SPEED * frameDt);
        currentPitch += (tgtPitch - currentPitch) * followAlpha;
        currentYaw += (targetYaw - currentYaw) * followAlpha;
        if (!Float.isFinite(currentPitch)) currentPitch = 0f;
        if(!Float.isFinite(currentYaw)) currentYaw= 0f;

        // no translation, camera sits at 0 0 0 and everything else is moved around it
        viewMat=new Matrix4f()
                .rotateX(basePitch + currentPitch)
                .rotateY(baseYaw + currentYaw);

        RenderData renderData = new RenderData();
        renderData.projMat = projMat;
        // same matrix for both fields
        renderData.projMatNormal = projMat;
        renderData.viewMat = viewMat;
        renderData.viewMatNoTranslation = viewMat;
        renderData.cameraPosition = new Vector3f(0f, 0f, 0f);
        renderData.cameraPositionD.set(0, 0, 0);
        renderData.fov = 90f;
        renderData.aspectRatio = (float) fbWidth / (float)fbHeight;
        renderData.screenDimensions.set(window.getWidth(),window.getHeight());
        renderData.renderDistance = 1f;
        renderData.namespace = panorama.modId;

        UniverseRenderers.SKYBOX.renderPreview(renderData, panorama.scape);
        boolean starVisible = panorama.star != null && (fromScene.starScale > 0f || toScene.starScale > 0f);
        Vector3f lightPos = panorama.star != null ? new Vector3f(panorama.star.model.position) : new Vector3f();
        BodyLight bodyLight = BodyLight.at(lightPos);

        if (starVisible){
            BodyRenderers.STAR.render(panorama.star, renderData);

            if(panorama.planet != null){
                BodyRenderers.PLANET.render(panorama.planet, renderData, bodyLight);
            }

            if(panorama.moon != null && (fromScene.moonVisible || toScene.moonVisible)) {
                panorama.moon.model.position.set(lerp(fromScene.moonPosition, toScene.moonPosition, sceneBlend));
                panorama.moon.model.rotation.set(lerp(fromScene.moonRotation, toScene.moonRotation,sceneBlend));
                panorama.moon.model.scale = lerp(fromScene.moonScale, toScene.moonScale, sceneBlend);
                BodyRenderers.PLANET.render(panorama.moon, renderData, bodyLight);
            }
            UniverseRenderers.LENS_FLARE.beginFrame();
            UniverseRenderers.LENS_FLARE.addSource(panorama.star);
            UniverseRenderers.LENS_FLARE.endFrame(renderData.projMatNormal, renderData.viewMat);
            UniverseRenderers.LENS_FLARE.renderRaw();
        }

        if (panorama.hole != null && (fromScene.blackHoleVisible || toScene.blackHoleVisible)) {
            panorama.hole.model.position.set(lerp(fromScene.blackHolePosition, toScene.blackHolePosition, sceneBlend));
            panorama.hole.model.rotation.set(lerp(fromScene.blackHoleRotation,toScene.blackHoleRotation, sceneBlend));
            panorama.hole.model.scale = lerp(fromScene.blackHoleScale, toScene.blackHoleScale, sceneBlend);
            BodyRenderers.BLACK_HOLE.render(panorama.hole, renderData);
        }
        renderShips(panorama, sceneBlend, lightPos);

        // bloom has to be forced here, the title screen has no level pass to trigger it
        SoulBloomRenderer.forceRender();
    }

    @SubscribeEvent
    // fade overlay only while the title screen is up and something was already drawn
    public static void onRenderTickEnd(ShadeRenderEvent.RenderTick event) {
        if (!event.isEnd()) return;
        if(!hasRenderedOnce) return;
        if (!(Minecraft.getInstance().screen instanceof TitleScreen)) return;

        PanoramaEngine.tickFade();
        SoulPostEffect vignette=SoulPostEffectStorage.getEffect(CosmosMod.MODID, CosmosPostEffect.VIGNETTE.path());
        vignette.getFragment("overlay").setUniform("Gradient", PanoramaEngine.fadeAmount());
        vignette.shade();
    }

    // ships tilt a bit with the mouse too (pitchOffset / rollOffset), scaled up so you notice it
    private static void renderShips(Panorama panorama, float sceneBlend, Vector3f lightPos) {
        List<Panorama.Ship> ships = panorama.ships();
        if (ships.isEmpty()) return;

        float rollOffset = (float) Math.toDegrees(currentYaw) * SHIP_ROLL_SCALE;
        float pitchOff = (float)Math.toDegrees(currentPitch) * SHIP_PITCH_SCALE;

        int curScene = PanoramaEngine.currentSceneIndex();
        int tgtScene = PanoramaEngine.targetSceneIndex();

        if (shipLerpedPos.length != ships.size()) shipLerpedPos = new Vec3[ships.size()];

        for(int i = 0; i < ships.size(); i++) {
            Panorama.Ship ship = ships.get(i);

            int nearestScene = sceneBlend < 0.5f ? curScene : tgtScene;
            if(!ship.visibleInScene(nearestScene)) {
                shipLerpedPos[i] = null;
                continue;
            }

            shipLerpedPos[i] = lerpVec3(ship.posForScene(curScene), ship.posForScene(tgtScene), sceneBlend);
            Vec3 baseRot = lerpVec3(ship.rotationForScene(curScene), ship.rotationForScene(tgtScene), sceneBlend);
            Vec3 rot = new Vec3(baseRot.x + pitchOff, baseRot.y, baseRot.z + rollOffset);

            ShipRenderer.render(
                    shipLerpedPos[i], rot,
                    panorama.shipScale, viewMat, projMat,
                    thrusters(panorama.thrustType),
                    shipLightPos(lightPos));
        }
    }

    private static List<ShipRenderer.ThrustData> thrusters(ThrustRenderer.ThrustType type) {
        return List.of(
                new ShipRenderer.ThrustData(THRUST_LEFT, THRUST_ROTATION, THRUST_SCALE, type, 1f),
                new ShipRenderer.ThrustData(THRUST_RIGHT, THRUST_ROTATION, THRUST_SCALE, type, 1f));
    }

    // if the star is further than SHIP_LIGHT_MAX_DIST pull it in along the same direction, keeps the angle but not the distance
    private static Vector3f shipLightPos(Vector3f realStarPos){
        float lightDist = realStarPos.length();
        if(lightDist <= SHIP_LIGHT_MAX_DIST || lightDist == 0f) return realStarPos;
        return new Vector3f(realStarPos).mul(SHIP_LIGHT_MAX_DIST / lightDist);
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static Vector3f lerp(Vector3f a, Vector3f b, float t){
        return new Vector3f(lerp(a.x, b.x, t), lerp(a.y,b.y, t), lerp(a.z, b.z, t));
    }

    private static Vec3 lerpVec3(Vec3 a, Vec3 b, float t) {
        return new Vec3(
                a.x + (b.x - a.x) * t,
                a.y + (b.y - a.y) * t,
                a.z + (b.z - a.z) * t);
    }
}