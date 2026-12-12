package net.distant.cosmos.core.client.render.universe;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.data.sky.Sky;
import net.distant.cosmos.api.universe.data.sky.SkyBody;
import net.distant.cosmos.api.universe.registry.CosmosFramebuffer;
import net.distant.cosmos.api.universe.render.CosmosEngine;
import net.distant.cosmos.api.universe.render.CosmosRenderer;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.edit.RendererEvict;
import net.distant.cosmos.api.universe.render.Renderable;
import net.distant.cosmos.api.universe.render.cull.CullBounds;
import net.distant.cosmos.api.universe.render.cull.FrustumCuller;
import net.distant.cosmos.api.universe.render.cull.OcclusionCuller;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.api.universe.render.lod.LodSelector;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderEntityQueue;
import net.distant.cosmos.core.client.render.universe.lod.LodWarmer;
import net.distant.cosmos.core.client.render.universe.shadow.ShadowRenderer;
import net.distant.cosmos.core.client.render.universe.sky.SkyRenderer;
import net.distant.cosmos.core.client.render.universe.sky.SkySettings;
import net.distant.cosmos.core.client.render.universe.sky.atmosphere.SkyAtmosphereRenderer;
import net.distant.cosmos.core.client.render.universe.sky.flare.FlareBatch;
import net.distant.cosmos.core.client.render.universe.sky.vanilla.VanillaSky;
import net.distant.cosmos.core.client.render.weather.aurora.AuroraBlend;
import net.distant.cosmos.core.client.render.weather.aurora.AuroraRenderer;
import net.distant.cosmos.core.client.render.entity.blackhole.BlackholeWarpRenderer;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.distant.cosmos.core.client.weather.meteor.MeteorRenderHandler;
import net.distant.cosmos.core.client.weather.storm.StormRenderHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.context.SoulWorldQuery;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class MainRenderer implements CosmosRenderer {

    // how high up the camera has to be (fraction of the escape radius) before the whole system gets warmed
    private static final float SYSTEM_PREWARM_HEIGHT= 0.3f;
    // camera has to be inside entryRadius * this before we start warming that planets sky bodies
    private static final float PLANET_PREWARM_FACTOR = 2.5f;

    private static MainRenderer instance;

    private final FrustumCuller culler = new FrustumCuller();
    private final OcclusionCuller occlusion = new OcclusionCuller();
    // added LOD
    private final LodWarmer warmer= new LodWarmer();
    private final LodWarmer skyWarmer=new LodWarmer(false);
    private final LodWarmer hostWarmer =new LodWarmer(false);
    // added Atmosphere now according to jamiscus
    private final SkyAtmosphereRenderer atmosphere = new SkyAtmosphereRenderer();
    // todo : should redo shadow renderer properly one day
    private final ShadowRenderer shadow = new ShadowRenderer();
    // new aurora rendderer and its blend util
    private final AuroraRenderer aurora=new AuroraRenderer();
    private final AuroraBlend auroraFade = new AuroraBlend();
    private final SkyRenderer skyRenderer = new SkyRenderer(atmosphere);
    private final FlareBatch flares = new FlareBatch(UniverseRenderers.LENS_FLARE);
    private final List<CosmosRenderer> effects =List.of(UniverseRenderers.LENS_FLARE, shadow,atmosphere);
    private final BodyLight systemLight = new BodyLight();
    // added a warming system to prevent a lagspike when joining world
    private final List<Body> skyWarmList =new ArrayList<>();
    private final List<Body> systemWarmList =new ArrayList<>();
    private final List<Body> hostWarmList = new ArrayList<>();
    private Planet skyWarmPlanet;
    private boolean systemPrewarmed;
    private int skyBodyCount = -1;
    private String lastDimensionId = null;
    private Sky sky;
    private float auroraBlend;

    private static final int SHADER_SKY_NONE = 0;
    private static final int SHADER_SKY_PLANET = 1;
    private static final int SHADER_SKY_SPACE = 2;
    private int deferredShaderSkyMode = SHADER_SKY_NONE;
    private boolean deferredWeatherPending;

    public static void init() {
        instance = new MainRenderer();
        CosmosEngine.register(instance);
        RendererEvict evict = new RendererEvict();
        Cosmos.addListener(evict);
        CosmosEngine.register(evict);
    }

    public static void resetDimensionTracking() {
        SkySettings.invalidate();
        DistantHorizonsCompat.clearDhOverrides();
        ShaderCompat.clearCosmosSunState();
        ShaderEntityQueue.clear();
        if (instance != null) {
            instance.lastDimensionId = null;
            instance.deferredShaderSkyMode = SHADER_SKY_NONE;
            instance.deferredWeatherPending = false;
        }
    }

    // works out which way the star is before renderLevel does anything, iris shadow passes and the pack sky read it.
    // same for planet skies and space (rotating local frames too)
    public static void resolveShaderSunState(float partialTick){
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            ShaderCompat.clearCosmosSunState();
            return;
        }

        String dimId = mc.level.dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimId);
        if (starScape == null) {
            ShaderCompat.clearCosmosSunState();
            return;
        }

        Camera cam = mc.gameRenderer != null ? mc.gameRenderer.getMainCamera() : null;
        Vec3 camPos = (cam != null && cam.isInitialized())
                ? cam.getPosition()
                : mc.player.getEyePosition(partialTick);

        if (dimId.equals(starScape.dimensionId)) {
            Vector3f starPos = ShadowRenderer.getLightPosition(starScape);
            Vector3f dir = new Vector3f(
                    (float) (starPos.x - camPos.x),
                    (float) (starPos.y - camPos.y),
                    (float) (starPos.z - camPos.z)
            );
            if (dir.lengthSquared() < 1.0E-6f) {
                dir.set(0f, 1f, 0f);
            } else {
                dir.normalize();
            }
            ShaderCompat.applyResolvedSpaceSun(dir);
            return;
        }

        Body host = Cosmos.findBodyByDimension(dimId);
        Sky hostSky = host != null ? host.sky : null;
        if(hostSky != null && SkySettings.isCustomSkyboxEnabled() && instance != null) {
            instance.skyRenderer.resolveEarlyShaderSun(starScape, hostSky, dimId, camPos.y, partialTick);
        } else {
            ShaderCompat.clearCosmosSunState();
        }
    }

    @Override
    public void onInit(RenderData renderData) {
        for(CosmosRenderer effect : effects) effect.onInit(renderData);
    }

    @Override
    public void afterSky(RenderData renderData){
        ShaderCompat.beginFrame();
        DistantHorizonsCompat.beginFrame();
        BlackholeWarpRenderer.clear();
        ShaderEntityQueue.clear();
        deferredShaderSkyMode = SHADER_SKY_NONE;
        deferredWeatherPending = false;
        if (ShaderCompat.isShaderPackInUse()){
            prepareShaderSky(renderData);
            return;
        }
        renderSky(renderData);
        renderAurora(renderData);
        VanillaSky.render();
    }

    private void prepareShaderSky(RenderData renderData){
        flares.reset();
        atmosphere.beginFrame();
        updateDimensionBinding(renderData);
        updateAurora(renderData);

        StarScape current = Cosmos.getCurrent();
        if(current == null) return;
        if (!renderData.dimensionId.equals(current.dimensionId)){
            if (sky != null && SkySettings.skybox()){
                skyRenderer.prepareFrameState(renderData, current, sky);
                deferredShaderSkyMode = SHADER_SKY_PLANET;
            }
            return;
        }
        deferredShaderSkyMode = SHADER_SKY_SPACE;
    }

    private void updateDimensionBinding(RenderData renderData) {
        if(!renderData.dimensionId.equals(lastDimensionId)) {
            StarScape found = Cosmos.findStarScapeByDimension(renderData.dimensionId);
            Cosmos.setCurrent(found);
            lastDimensionId = renderData.dimensionId;
            Body host = Cosmos.findBodyByDimension(renderData.dimensionId);
            sky = host != null ? host.sky : null;
            bindSky(renderData.dimensionId, found, host);

            boolean inSystem =found != null && renderData.dimensionId.equals(found.dimensionId);

            if(!(inSystem && systemPrewarmed)) {
                warmer.reset();
            }

            systemPrewarmed = false;
            hostWarmer.reset();
            hostWarmList.clear();
            resetSkyState();

            if (!(host instanceof Planet planet && planet == skyWarmPlanet)) resetSkyWarm();

            skyWarmPlanet = null;
        }
    }

    private void renderSky(RenderData renderData) {
        flares.reset();
        atmosphere.beginFrame();

        // dimension changed so everything tied to the old one gets reset (current starscape,
        // sky, the warmers)
        // the system warmer is kept if we already prewarmed it from space, otherwise lods
        // would have to be built agian
        updateDimensionBinding(renderData);

        updateAurora(renderData);
        StarScape current = Cosmos.getCurrent();
        if(current == null) return;
        if (!renderData.dimensionId.equals(current.dimensionId)){
            if(sky != null && SkySettings.skybox()){
                culler.update(renderData.projMat, renderData.viewMat);
                renderData.frustum=culler;
                skyRenderer.render(renderData, current, sky, flares);
                // added warming to the sky as well now
                warmSky(current, renderData);
                warmHost(renderData);
                prewarmSystem(current, renderData);
            }
            return;
        }
        renderSpaceBodies(renderData, current);
    }

    private void renderSpaceBodies(RenderData renderData, StarScape current){
        // finally done with the sky
        if (SkySettings.skybox()) UniverseRenderers.SKYBOX.render(renderData, current);
        culler.update(renderData.projMat, renderData.viewMat);
        renderData.frustum = culler;

        List<Renderable> sorted = Cosmos.getRenderSorter(current).getFarToNear(current, renderData.cameraPosition);
        int size = sorted.size();
        occlusion.update(sorted, renderData.cameraPositionD);

        float m11 = renderData.projMat.m11();
        bakeClouds(sorted, renderData, m11);
        systemLight.set(current.stars().isEmpty() ? BodyLight.DEFAULT.position() : current.stars().get(0).model.position, BodyLight.DEFAULT.color());

        for (int i = 0; i < size; i++){
            Renderable entry =sorted.get(i);
            boolean bodyVisible = entry instanceof Body body && culler.isVisible(entry.model().position, CullBounds.bodyRadius(body, entry.model())) && !occlusion.isOccluded(i);
            // body is culled or occluded, but its rings can still be on screen so draw just those
            if(!bodyVisible) {
                if(entry instanceof Planet planet && !planet.rings.isEmpty()){
                    BodyRenderers.PLANET.renderRings(planet,renderData, systemLight);
                    SoulBloomRenderer.bind();
                }
                continue;
            }
            renderData.lod = LodSelector.level(entry.model(), renderData.cameraPositionD, m11);
            entry.render(renderData);
            if(entry instanceof Star star){
                entry.render(renderData);
                flares.add(star);
            }
            SoulBloomRenderer.bind();
        }
        warmer.update(sorted, renderData);
        renderData.lod = 1;
        prewarmPlanet(current, renderData);
    }

    @Override
    public void afterParticles(RenderData renderData) {
        if (!ShaderCompat.isShaderPackInUse()) {
            flares.end(renderData.projMatNormal, renderData.viewMat);
        }
        for (CosmosRenderer effect : effects) effect.afterParticles(renderData);
    }

    @Override
    public void afterWeather(RenderData renderData) {
        for(CosmosRenderer effect : effects) effect.afterWeather(renderData);
        if (ShaderCompat.isShaderPackInUse()) {
            deferredWeatherPending = true;
            return;
        }
        MeteorRenderHandler.render();
        StormRenderHandler.render();
    }

    @Override
    public void afterLevel(RenderData renderData){
        if (ShaderCompat.isShaderPackInUse()) {
            renderAfterLevelForShaders(renderData);
            return;
        }
        BlackholeWarpRenderer.flush(renderData);
        flares.render();
    }

    private void renderAfterLevelForShaders(RenderData renderData) {
        int skyMode = deferredShaderSkyMode;
        boolean runWeather = deferredWeatherPending;
        deferredShaderSkyMode = SHADER_SKY_NONE;
        deferredWeatherPending = false;

        boolean drewSky = false;
        boolean replaceSky = false;
        float spaceReveal = 0f;

        StarScape current = Cosmos.getCurrent();
        if(skyMode != SHADER_SKY_NONE && current != null && ShaderCompat.beginSkyOverlayPass()) {
            try {
                if (skyMode == SHADER_SKY_SPACE) {
                    renderSpaceBodies(renderData, current);
                    replaceSky = true;
                    spaceReveal = 1f;
                    drewSky = true;
                } else if (skyMode == SHADER_SKY_PLANET && sky != null && SkySettings.skybox()) {
                    culler.update(renderData.projMat, renderData.viewMat);
                    renderData.frustum = culler;
                    skyRenderer.renderPreparedSky(renderData, current, sky, flares);
                    renderAurora(renderData);
                    warmSky(current, renderData);
                    warmHost(renderData);
                    prewarmSystem(current, renderData);
                    float reveal = skyRenderer.shaderSpaceReveal();
                    replaceSky = !SkySettings.atmosphere() || reveal >= 0.998f;
                    spaceReveal = replaceSky ? 1f : reveal;
                    drewSky = true;
                }
            } finally {
                ShaderCompat.endSkyOverlayPass();
            }
            if (drewSky) {
                ShaderCompat.compositeSkyOverlayToMainTarget(replaceSky, spaceReveal);
            }
        }

        flares.end(renderData.projMatNormal, renderData.viewMat);

        boolean anyOverlay = drewSky || ShaderEntityQueue.hasPending() || runWeather || BlackholeWarpRenderer.hasPending();
        if(ShaderCompat.beginEntityOverlayPass()) {
            try {
                ShaderEntityQueue.flush();
                if (runWeather) {
                    MeteorRenderHandler.render();
                    StormRenderHandler.render();
                }
                BlackholeWarpRenderer.flush(renderData);
                flares.render();
            } finally {
                ShaderCompat.endEntityOverlayPass(anyOverlay);
            }
        } else {
            ShaderEntityQueue.clear();
            BlackholeWarpRenderer.clear();
        }
    }
    @Override
    public void onEdit(RenderData renderData){
        if (renderData.dimensionId == null) return;
        StarScape found = Cosmos.findStarScapeByDimension(renderData.dimensionId);
        Body host = Cosmos.findBodyByDimension(renderData.dimensionId);
        if (found != Cosmos.getCurrent()) {
            Cosmos.setCurrent(found);
            warmer.reset();
            systemPrewarmed = false;
            resetSkyState();
        }
        Sky hostSky = host != null ? host.sky : null;
        SkySettings.invalidate();
        bindSky(renderData.dimensionId, found, host);
        if(hostSky != sky) {
            sky = hostSky;
            resetSkyWarm();
        }
        hostWarmer.reset();
        hostWarmList.clear();
    }

    @Override
    public void onReload(RenderData renderData) {
        SkySettings.invalidate();
        DistantHorizonsCompat.onReload();
        ShaderCompat.onReload();
        deferredShaderSkyMode = SHADER_SKY_NONE;
        deferredWeatherPending = false;
        lastDimensionId= null;
        UniverseRenderers.SKYBOX.clearCache();
        BodyRenderers.clearCaches();
        for(CosmosRenderer effect : effects) effect.onReload(renderData);
        warmer.reset();
        systemPrewarmed = false;
        skyWarmPlanet = null;
        hostWarmer.reset();
        hostWarmList.clear();
        resetSkyState();
        resetSkyWarm();
    }

    // cloud fields get baked before the first body is drawn, a bake binds its own fbo and would pull the
    // target out from under a planet that is half drawn. only planets that are on screen and close enough to animate.
    // walks near to far: the bakes share a small per frame budget and the planet you are looking at should get it first
    private void bakeClouds(List<Renderable> sorted, RenderData renderData, float m11) {
        BodyRenderers.PLANET.beginCloudBakes();
        for (int i = sorted.size() - 1; i >= 0; i--){
            Renderable entry = sorted.get(i);
            if (!(entry instanceof Planet planet) || planet.clouds == null) continue;
            if (!culler.isVisible(entry.model().position, CullBounds.bodyRadius(planet, entry.model())) || occlusion.isOccluded(i)) continue;
            int lodLevel = LodSelector.level(entry.model(), renderData.cameraPositionD, m11);
            DetailTier tier = DetailTier.of(lodLevel);
            if (tier.isCoarserThan(DetailTier.MEDIUM)) continue;
            BodyRenderers.PLANET.bakeClouds(planet, tier);
        }
    }

    private void bindSky(String dimensionId, StarScape starScape, Body host){
        boolean custom = starScape != null && (host != null ? host.sky != null : dimensionId.equals(starScape.dimensionId));
        boolean atmosphere = custom && host != null && host.sky.hasAtmosphere();
        SkySettings.bind(custom, atmosphere);
        DistantHorizonsCompat.syncDhOverridesForCurrentState();
    }

    private void updateAurora(RenderData renderData){
        if(!hasAurora() || !aurora.enabled()){
            auroraBlend = 0f;
            atmosphere.setAurora(null, 0f, 0f);
            return;
        }

        float visibility =Mth.clamp(SoulWorldQuery.getStarBrightness() * 2f, 0f, 1f);
        auroraBlend = auroraFade.update(sky.weather.aurora, visibility);
        atmosphere.setAurora(sky.weather.aurora, auroraBlend, aurora.glowPhase(renderData));
    }

    private void renderAurora(RenderData renderData){
        if(auroraBlend <= 0f || !hasAurora()) return;

        aurora.render(sky.weather.aurora, auroraBlend, renderData);
    }

    private boolean hasAurora(){
        return sky != null && SkySettings.skybox() && sky.hasWeather() && sky.weather.aurora != null;
    }

    private void resetSkyState(){
        skyRenderer.reset();
        auroraFade.reset();
    }

    private void resetSkyWarm(){
        skyWarmer.reset();
        skyWarmList.clear();
        skyBodyCount = -1;
    }

    private void warmSky(StarScape current,RenderData renderData) {
        int bodies = sky.bodies.size();
        if(skyWarmer.isComplete() && bodies == skyBodyCount) return;
        skyBodyCount = bodies;
        skyWarmList.clear();
        for(SkyBody skyBody : sky.bodies) {
            Body body = current.get(skyBody.objectPath);
            if(body != null) skyWarmList.add(body);
        }
        skyWarmer.update(skyWarmList, renderData);
        renderData.lod = 1;
    }

    private void warmHost(RenderData renderData) {
        Body host = Cosmos.findBodyByDimension(renderData.dimensionId);

        if(!(host instanceof Planet) || hostWarmer.isComplete()) {
            return;
        }

        hostWarmList.clear();
        hostWarmList.add(host);
        hostWarmer.update(hostWarmList, renderData);
        renderData.lod = 1;
    }

    private void prewarmSystem(StarScape current, RenderData renderData){
        Body host = Cosmos.findBodyByDimension(renderData.dimensionId);

        if(host == null || host.dimensionEscapeRadius <= 0f || renderData.cameraPositionD.y < host.dimensionEscapeRadius * SYSTEM_PREWARM_HEIGHT){
            return;
        }

        systemWarmList.clear();
        systemWarmList.addAll(current.stars());
        systemWarmList.addAll(current.planets());
        warmer.update(systemWarmList, renderData);
        renderData.lod = 1;
        systemPrewarmed = true;
    }

    private void prewarmPlanet(StarScape current, RenderData renderData) {
        // closest planet that has its own dimension + sky and is inside reach
        // (squared distance compare so no sqrt)
        Planet nearest = null;
        float nearestDistance = Float.MAX_VALUE;

        //float nearestDistance = Float.MIN_VALUE;
        for(Planet planet : current.planets()){
            if (planet.dimensionId == null || planet.sky == null){
                continue;
            }
            float reach = PlanetEntry.entryRadius(planet) * PLANET_PREWARM_FACTOR;
            float dist = renderData.cameraPosition.distanceSquared(planet.model.position);

            if(dist <= reach * reach && dist < nearestDistance) {
                nearestDistance=dist;
                nearest= planet;
            }
        }
        if (nearest == null) {
            return;
        }

        if (nearest != skyWarmPlanet){
            skyWarmPlanet = nearest;
            skyWarmer.reset();
            skyWarmList.clear();
            skyBodyCount=nearest.sky.bodies.size();

            for (SkyBody skyBody : nearest.sky.bodies){
                Body body = current.get(skyBody.objectPath);

                if(body != null){
                    skyWarmList.add(body);
                }
            }
        }

        if(nearest.sky.hasAtmosphere()) {
            atmosphere.prepare(nearest.sky.atmosphere);
        }

        if (!skyWarmer.isComplete()){
            skyWarmer.update(skyWarmList, renderData);
            renderData.lod = 1;
        }
    }

    @Override
    public void renderTickStart(RenderData renderData){
        // wipes the deferred fbo at the start of every tick

        SoulFBO deferred = CosmosFramebuffer.DEFERRED.get();
        if(deferred == null) return;
        // dont forget to bind before crearing
        deferred.bind();
        deferred.clear();
        deferred.unbind();
    }
}