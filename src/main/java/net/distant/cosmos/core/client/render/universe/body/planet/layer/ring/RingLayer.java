package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.distant.cosmos.api.universe.collision.CosmosCollision;
import net.distant.cosmos.api.universe.collision.CosmosCollisionHook;
import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.cull.CullBounds;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.PlanetLayer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.client.render.universe.math.ViewSpace;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;

public class RingLayer implements PlanetLayer {
    private static final float ZONE_RADIUS_RATIO = 0.5f;
    private static final float PARTICLE_EDGE_SCALE = 0.05f;
    // private static final float MIN_VISIBLE_NDC = 0.0016f;
    // same as PX_ZERO_LO in ring/lod.glsl (thinned dots keep showing down to this)
    private static final float MIN_VISIBLE_NDC = 0.0004f;
    private static final float REF_PROJ_SCALE = 1.6f;
    private static final float DIST_JITTER_MIN = 0.97f;
    private static final float MIN_PRESENCE = 0.002f;
    private static final float ZONE_OUTER_PAD = 1.05f;

    private static final Vector3f ORIGIN = new Vector3f(0f, 0f, 0f);
    private static final Vector3f UNIT = new Vector3f(1f, 1f, 1f);
    private final RingDiscRenderer disc = new RingDiscRenderer();
    private final RingParticleRenderer particles=new RingParticleRenderer();
    private final Map<Ring,RingState> states = new IdentityHashMap<>();
    private final Vector3f ringScaleTmp = new Vector3f();
    private final Vector3f planetPos =new Vector3f();
    private final Vector3f deltaTmp = new Vector3f();
    private final Vector3f lightRel = new Vector3f();
    private final Vector3f ringNormal = new Vector3f();
    private final Vector3f ringAxisX = new Vector3f();
    private final Vector3f ringAxisZ = new Vector3f();
    private final Vector3f planetScaleTmp = new Vector3f();
    private final Matrix4f planetInvTmp= new Matrix4f();
    private final Matrix4f ringMMTmp = new Matrix4f();
    private final Matrix4f skyTiltTmp = new Matrix4f();
    private final Matrix4f bodyRotTmp = new Matrix4f();
    private final Matrix4f ringRotTmp = new Matrix4f();

    @Override
    public boolean appliesTo(Planet planet) {
        return !planet.rings.isEmpty();
    }

    @Override
    public void render(RenderPass pass, Planet planet, Model placement, RenderData frameData, BodyLight hostLight) {
        if (pass.isSky()) renderSky(planet, placement, frameData, hostLight);
        else renderWorld(planet, frameData, hostLight);
    }
    public void setParticlePresence(Ring ring, float presence){
        state(ring).particlePresence = Math.max(0.0f, Math.min(1.0f, presence));
    }

    @Override
    public void evict(Planet planet) {
        for (Ring ring : planet.rings) states.remove(ring);
    }

    @Override
    public void clear() {
        states.clear();
    }

    public void warm(Planet planet, RenderData frameData, boolean withParticles) {
        Vector3f planetPosition = planetPos.set(planet.model.position);
        Matrix4f planetInverseModel = planetInverse(planet.model, frameData);
        ViewSpace.cameraRelative(BodyLight.DEFAULT.position(), frameData.cameraPositionD, lightRel);

        for (Ring ring : planet.rings) {
            if (ring.scale.y <= 0f) continue;
            RingState ringState =state(ring);
            float renderDist = lodDistance(ring);
            boolean ringHasParticles = ring.particleCount > 0 && ring.particleSize > 0f;
            RingLodTiers tiers = ringHasParticles
                    ? ringState.tiersFor(ring.particleCount, ring.particleSize, ring.particleHeight, ring.scale.x, ring.scale.y, renderDist) : null;
            ringScaleTmp.set(1f, 1f, 1f);
            Matrix4f ringModel = ringMMTmp.set(ModelMatrices.cameraTranslatedModelMatrix(
                    planetPosition, ring.rotation,ringScaleTmp, frameData.cameraPositionD));

            if (withParticles && tiers != null) {
                particles.render(ringState, ring, frameData,planetPosition, ringModel, planetInverseModel, lightRel,
                        BodyLight.DEFAULT.color(), ring.scale.x, ring.scale.y, tiers,1f, RingShape.of(frameData.namespace), true);
            }
            disc.render(ringState, ring, frameData, ringModel, planetInverseModel, lightRel,
                    BodyLight.DEFAULT.color(), ring.scale.x, ring.scale.y, tiers, 0f,0f, 1f, false, true);
        }
    }


    private void renderWorld(Planet planet, RenderData frameData, BodyLight hostLight) {
        Vector3f planetPosition= planetPos.set(planet.model.position);
        Matrix4f planetInverseModel = planetInverse(planet.model, frameData);
        for (Ring ring : planet.rings) {
            renderRing(ring, planetPosition, frameData, planetInverseModel, hostLight.position(), hostLight.color());
        }
    }

    private void renderSky(Planet planet, Model placement, RenderData frameData, BodyLight hostLight) {
        Matrix4f planetInverseModel = planetInverse(placement, frameData);

        ViewSpace.cameraRelative(hostLight.position(), frameData.cameraPositionD, lightRel);

        float scaleRatio = placement.scale / planet.model.scale;

        Matrix4f skyTilt = skyTiltTmp.set(ModelMatrices.modelMatrix(ORIGIN, placement.rotation, UNIT));
        Matrix4f bodyRotInv=bodyRotTmp.set(ModelMatrices.modelMatrix(ORIGIN, planet.model.rotation, UNIT)).invert();
        skyTilt.mul(bodyRotInv);
        for (Ring ring : planet.rings) {
            if (ring.scale.y <= 0f) continue;

            Matrix4f ringRotation = ringRotTmp.set(skyTilt).mul(ModelMatrices.modelMatrix(ORIGIN, ring.rotation, UNIT));
            Matrix4f ringModel = ringMMTmp.set(ModelMatrices.cameraTranslatedModelMatrix(
                            placement.position, ORIGIN, UNIT, frameData.cameraPositionD))
                    .mul(ringRotation)
                    .scale(scaleRatio);
            RingState ringState = state(ring);

            disc.render(ringState, ring, frameData, ringModel, planetInverseModel, lightRel,
                    hostLight.color(), ring.scale.x, ring.scale.y, null, 0f, 0f, 0f, true, false);
        }
    }

    private void renderRing(Ring ring,
                            Vector3f planetPosition,
                            RenderData frameData,
                            Matrix4f planetInverseModel,
                            Vector3f lightPos,
                            Vector3f lightColor) {
        float innerRad = ring.scale.x;
        float outerRadius = ring.scale.y;
        if (outerRadius <= 0f) return;
        float renderDist = lodDistance(ring);
        float outerSphere = CullBounds.ringOuter(ring);
        float zoneInner = innerRad * ZONE_RADIUS_RATIO;
        float zoneOuter = outerRadius * ZONE_RADIUS_RATIO * ZONE_OUTER_PAD;

        ringScaleTmp.set(1f, 1f, 1f);
        Matrix4f modelMat = ModelMatrices.modelMatrix(planetPosition, ring.rotation, ringScaleTmp);

        // camera delta with the player offset added
        double preciseDx= frameData.cameraPositionD.x() - (double) planetPosition.x()
                + (frameData.playerPosition.x() - frameData.cameraPosition.x());
        double preciseDy = frameData.cameraPositionD.y() - (double) planetPosition.y()
                + (frameData.playerPosition.y() - frameData.cameraPosition.y());
        double preciseDz = frameData.cameraPositionD.z() - (double) planetPosition.z()
                + (frameData.playerPosition.z() - frameData.cameraPosition.z());
        Vector3f preciseDelta = deltaTmp.set((float)preciseDx, (float)preciseDy, (float)preciseDz);
        float cameraDistSq =preciseDelta.lengthSquared();

        RingState ringState = state(ring);

        boolean hasParticles = ring.particleCount > 0 && ring.particleSize > 0f;
        float presence = hasParticles ? ringState.particlePresence : 0.0f;
        RingLodTiers tiers = hasParticles
                ? ringState.tiersFor(ring.particleCount, ring.particleSize, ring.particleHeight, innerRad, outerRadius, renderDist) : null;
        RingShape shape = RingShape.of(frameData.namespace);
        // far tier can reach less than the lod setting, see RingLodTiers
        // float reach = tiers != null ? tiers.reach[RingLodTiers.COUNT - 1] : renderDist;
        float reach = tiers != null ? tiers.drawReach() : renderDist;

        float zoneReach = reach / DIST_JITTER_MIN;
        boolean inParticleZone = presence > MIN_PRESENCE
                && inParticleZone(preciseDelta,modelMat, zoneInner, zoneOuter, zoneReach, ring.particleHeight * RingLodTiers.HALO_REACH * 2f, shape);
        float doubleCullRadius = (outerSphere + renderDist) * 2f;
        Matrix4f ringModel = ringMMTmp.set(ModelMatrices.cameraTranslatedModelMatrix(
                planetPosition, ring.rotation, ringScaleTmp, frameData.cameraPositionD));
        ViewSpace.cameraRelative(lightPos, frameData.cameraPositionD,lightRel);

        if (inParticleZone) {
            particles.render(ringState, ring, frameData, planetPosition, ringModel, planetInverseModel, lightRel,
                    lightColor, innerRad, outerRadius, tiers, presence, shape, false);
        }

        if (frameData.frustum != null && !frameData.frustum.isVisible(planetPosition, outerSphere+reach)) return;

        disc.render(ringState, ring, frameData, ringModel, planetInverseModel, lightRel,
                lightColor, innerRad, outerRadius, tiers,
                cameraDistSq, doubleCullRadius, presence, false, false);
    }

    private Matrix4f planetInverse(Model model, RenderData frameData) {
        planetScaleTmp.set(model.scale, model.scale, model.scale);
        return planetInvTmp.set(ModelMatrices.cameraTranslatedModelMatrix(
                model.position,
                model.rotation,
                planetScaleTmp,
                frameData.cameraPositionD)).invert();
    }

    private RingState state(Ring ring) {
        return states.computeIfAbsent(ring,ringKey -> new RingState());
    }

    private boolean inParticleZone(Vector3f cameraToPlanet,
                                   Matrix4f modelMat,
                                   float zoneInner,
                                   float zoneOuter,
                                   float reach,
                                   float ringHeight,
                                   RingShape shape) {
        float verticalReach = reach/RingParticleRenderer.VERTICAL_STRETCH + ringHeight * 0.5f;
        float horizontalReach = reach / RingParticleRenderer.HORIZONTAL_STRETCH;
        CosmosCollisionHook hook = shape.isRound() ? CosmosCollision.ringZone() : null;
        if (hook == null){
            return sphereIntersectsAnnulus(cameraToPlanet, modelMat, zoneInner, zoneOuter, horizontalReach, verticalReach);
        }
        ringNormal.set(0f, 1f, 0f);
        modelMat.transformDirection(ringNormal);
        if (Math.abs(cameraToPlanet.dot(ringNormal)) > verticalReach) return false;
        return hook.inRingZone(cameraToPlanet,modelMat, zoneInner, zoneOuter, horizontalReach,ringHeight);
    }
    // particles under MIN_VISIBLE_NDC arent worth drawing so lod distance is capped there, REF_PROJ_SCALE is fixed
    private static float lodDistance(Ring ring) {
        float configured = ring.particleLod;
        if (ring.particleSize <= 0f) return configured;
        float particleEdge = ring.particleSize * PARTICLE_EDGE_SCALE;
        float visibleReach = particleEdge * REF_PROJ_SCALE / MIN_VISIBLE_NDC;
        return Math.max(Math.min(configured, visibleReach), 1.0f);
    }

    // annulus not disc
    private boolean sphereIntersectsAnnulus(Vector3f playerToPlanetDelta,
                                            Matrix4f modelMat,
                                            float innerRad,
                                            float outerRadius,
                                            float reach,
                                            float verticalReach) {
        ringNormal.set(0f, 1f, 0f);
        modelMat.transformDirection(ringNormal);
        float distToPlane= playerToPlanetDelta.dot(ringNormal);
        if (Math.abs(distToPlane) > verticalReach) return false;

        ringAxisX.set(1f, 0f, 0f);
        modelMat.transformDirection(ringAxisX);
        ringAxisZ.set(0f, 0f, 1f);
        modelMat.transformDirection(ringAxisZ);
        float ringLocalX = playerToPlanetDelta.dot(ringAxisX);
        float ringLocalZ = playerToPlanetDelta.dot(ringAxisZ);
        // chebyshev distance, the default ring is square so its max(x, z) and not the length
        // float radialDist = Math.max(Math.abs(localX), Math.abs(localZ));
        float radialDist = (float) RingParticleRenderer.superellipseRadius(ringLocalX, ringLocalZ);

        if (radialDist > outerRadius + reach) return false;

        return radialDist >= innerRad || innerRad - radialDist <= reach;
    }
}
