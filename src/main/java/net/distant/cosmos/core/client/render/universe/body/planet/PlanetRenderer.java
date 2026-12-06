package net.distant.cosmos.core.client.render.universe.body.planet;

import net.distant.cosmos.api.universe.collision.CosmosCollision;
import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderer;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.PlanetLayer;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.atmosphere.AtmosphereLayer;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.cloud.CloudLayer;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.ring.RingLayer;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.surface.SurfaceLayer;
import net.distant.cosmos.core.client.render.universe.debug.BoundRenderer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.util.CosmosDebug;
import net.soul.shade.api.shard.Color;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

public class PlanetRenderer implements BodyRenderer<Planet> {

    // rings get called on their own too (MainRenderer for culled planets, LodWarmer for warming)
    private final RingLayer ringLayer = new RingLayer();
    private final CloudLayer cloudLayer = new CloudLayer();
    private final List<PlanetLayer> layers = List.of(new SurfaceLayer(), cloudLayer, new AtmosphereLayer(), ringLayer);

    public PlanetRenderer() {}
    @Override
    public Class<Planet> bodyType() {
        return Planet.class;
    }

    @Override
    public boolean isLit(){
        return true;
    }

    // everything else gets 2x in the sky, planets stay 1x
    @Override
    public float skyScaleFactor() {
        return 1f;
    }

    @Override
    public void render(Planet planet, RenderData frameData, BodyLight hostLight, Color debugColor) {
        draw(RenderPass.WORLD, planet, planet.model, frameData, hostLight);
        if(CosmosDebug.isEnabled()){
            Color debugBoundsColor= debugColor != null ? debugColor : BoundRenderer.RED;
            Model planetModel = planet.model;
            float atmosphereBoundingScale = AtmosphereLayer.boundingScale(planet);

            if(!CosmosCollision.drawEntryBounds(planetModel.position, atmosphereBoundingScale, debugBoundsColor, frameData.viewMat,frameData.projMat)) {
                Matrix4f boundsModelMatrix = ModelMatrices.modelMatrix(
                        planetModel.position,
                        planetModel.rotation,
                        new Vector3f(atmosphereBoundingScale));
                BoundRenderer.drawBox(debugBoundsColor, boundsModelMatrix, frameData.viewMat, frameData.projMat);
            }
        }
    }
    @Override
    public void renderSky(Planet planet, Model placementModel, RenderData frameData,BodyLight hostLight) {
        draw(RenderPass.SKY, planet, placementModel, frameData, hostLight);
    }

    @Override
    public void warm(Planet planet, RenderData frameData){
        for (PlanetLayer planetLayer : layers) {
            if (planetLayer != ringLayer && planetLayer.appliesTo(planet)) planetLayer.warm(planet, frameData);
        }
    }

    public void renderRings(Planet planet, RenderData frameData, BodyLight hostLight) {
        if(ringLayer.appliesTo(planet)) ringLayer.render(RenderPass.WORLD, planet, planet.model, frameData, hostLight);
    }
    public void warmRings(Planet planet, RenderData frameData, boolean particles){
        if(ringLayer.appliesTo(planet)) ringLayer.warm(planet, frameData, particles);
    }

    // MainRenderer calls these before it draws anything (outside of bound fbos): once per frame to reset the
    // bake budget, then for every visible planet that is close enough to be worth a bake, nearest first
    public void beginCloudBakes() {
        cloudLayer.beginBakes();
    }

    public void bakeClouds(Planet planet, DetailTier tier) {
        cloudLayer.bake(planet, tier);
    }

    public void setRingPresence(Ring ring, float particlePresence) {
        ringLayer.setParticlePresence(ring, particlePresence);
    }

    // todo caches only get cleared on reload
    public void evict(Planet planet) {
        for (PlanetLayer planetLayer : layers) planetLayer.evict(planet);
    }
    public void clearCache() {
        for(PlanetLayer planetLayer : layers) planetLayer.clear();
    }
    private void draw(RenderPass drawPass, Planet planet, Model placementModel, RenderData frameData, BodyLight hostLight) {
        for (PlanetLayer planetLayer : layers){
            if (planetLayer.appliesTo(planet)) planetLayer.render(drawPass, planet, placementModel, frameData, hostLight);
        }
    }
}