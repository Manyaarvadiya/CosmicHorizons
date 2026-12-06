package net.distant.cosmos.core.client.render.panorama;

import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Atmosphere;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.data.sky.Skybox;
import net.distant.cosmos.api.universe.render.panorama.Panorama;
import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.distant.cosmos.api.universe.render.panorama.PanoramaMusic;
import net.distant.cosmos.core.client.render.ship.ThrustRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector2f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.MOD, value = {Dist.CLIENT})
public class CosmosPanorama {

    public static final String MOD_ID = PanoramaEngine.HOME; // added it so home could be set to another mod if needed


    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event){
        event.enqueueWork(CosmosPanorama::register);
    }

    public static void register(){
        PanoramaEngine.register(build());
    }

    public static void unregister() {
        PanoramaEngine.unregister(MOD_ID);
    }

    // builds the whole title screen scene. scenes = camera + planet + black hole positions, the engine blends from one to the next
    // all the numbers below were tuned by eye in game, none of them mean anything real
    // todo: move this into a json at some point, data driven panorama would be so much nicer, im with pacific here
    public static Panorama build() {
        StarScape starScape=new StarScape("Gaia BH 1");
        starScape.dimensionId = "cosmos:gaia_bh_1";

        Skybox skybox = new Skybox();
        skybox.type=Skybox.Type.PRE;
        skybox.shape = Skybox.Shape.CLASSIC;
        skybox.seed = 84L;
        skybox.coreColor = new Vector3f(1.0f, 0.98f, 0.9f);
        skybox.middleColor = new Vector3f(0.74f, 0.65f, 0.8f);
        skybox.edgeColor = new Vector3f(0.25f, 0.35f, 0.6f);
        skybox.distance = 0.325f;
        starScape.skybox=skybox;

        // 3 scenes, first two are similar (same star), the third is the far view with the big black hole
        Panorama.Scene firstScene = new Panorama.Scene(
                66f, 0f,
                new Vector3f(79800f, 4000f, -70850f), new Vector3f(6f, -23f, 25f), 22000f, 30000f, 1.4f,
                new Vector3f(2325f, -170f, 1000f), new Vector3f(-16f, -9.5f, -20.5f), 2160f, new Vector2f(3000f, 4335f),
                0
        ).withBlackHole(new Vector3f(-800000.00f, 3775.00f, 70000.00f), new Vector3f(22.00f, 9.00f, -3.50f), 5f);
        Panorama.Scene secondScene = new Panorama.Scene(
                66f, -5f,
                new Vector3f(79800f, 12700f, -70850f), new Vector3f(6f, -23f, 25f), 22000f, 30000f, 1.4f,
                new Vector3f(1850f, 550f, 775f), new Vector3f(-16f, -15.5f, -8f), 2160f, new Vector2f(3000f, 4335f),
                // 15500
                // 50000
                50000
        ).withBlackHole(new Vector3f(-800000.00f, 3775.00f, 70000.00f), new Vector3f(22.00f, 9.00f, -3.50f), 5f);

        Panorama.Scene thirdScene = new Panorama.Scene(
                -78f, -8f,
                new Vector3f(956000f, 4000f, -97600f), new Vector3f(6f, -23f, 25f), 9000f, 30000f, 1.4f,
                new Vector3f(41300f, -300f, -250f), new Vector3f(-18f, -20f, -5f), 2160f, new Vector2f(3000f, 4335f),
                0
        ).withBlackHole(new Vector3f(-14700f, 3775.00f, -17100f), new Vector3f(22.00f, 9.00f, -3.50f), 42625.0f);
        Star star = new Star();
        star.path = "vega";
        star.temperature(firstScene.starTemperatureK);
        star.luminosity = firstScene.starLuminosity;
        star.model.position.set(firstScene.starPosition);
        star.model.rotation.set(firstScene.starRotation);
        star.model.scale = firstScene.starScale;
        starScape.put(star);

        Planet planet = new Planet();
        planet.path = "erebus";
        planet.model.position.set(firstScene.planetPosition);
        planet.model.rotation.set(firstScene.planetRotation);
        planet.model.scale = firstScene.planetScale;
        planet.model.setShard("cosmos", "cosmos:shape/cube");
        // texture names follow the same folder layout as the system textures
        planet.textures.albedo = "cosmos:textures/universe/system/gaia_bh_1/erebus/albedo.png";
        planet.textures.night = "cosmos:textures/universe/system/gaia_bh_1/erebus/night.png";
        planet.textures.specular = "cosmos:textures/universe/system/gaia_bh_1/erebus/specular.png";
        planet.textures.normal = "cosmos:textures/universe/system/gaia_bh_1/erebus/normal.png";
        planet.textures.emitDay = true;
        planet.textures.emitNight = true;
        planet.textures.emitStrength = 0.13f;

        // atmosphere numbers tuned to not look like a blue blob
        planet.atmosphere= new Atmosphere();
        planet.atmosphere.falloff = 10.86f;
        planet.atmosphere.scatter = 23.8f;
        planet.atmosphere.wavelength = new Vector3f(400f, 480f, 410f);

        Ring ringA = new Ring();
        ringA.name = "A";
        ringA.rotation.set(firstScene.planetRotation);
        ringA.scale.set(firstScene.ringScale(0));
        ringA.texture = "cosmos:textures/universe/system/gaia_bh_1/erebus/ring.png";
        ringA.particleCount = firstScene.ringParticleCount(0);
        // ringA.particleSize = 65.5f;
        // ringA.particleHeight = 70f;
        // ringA.particleLod = 2500f;
        // ringA.particleSize = 34f;
        // ringA.particleLod = 5000f;
        // looked empty past that. size 180 = same pixel size per tier, 5.3x the reach (3385), fewer instances because the ring width caps the window
        // ringA.particleSize = 180f;
        ringA.particleSize = 60f;
        ringA.particleHeight = 30f;
        ringA.particleLod = 5000f;
        ringA.particleTexture = "cosmos:textures/universe/system/gaia_bh_1/erebus/particle.png";
        planet.addRing(ringA);
        starScape.put(planet);

        BlackHole gaiaHole = new BlackHole();
        gaiaHole.path = "gaia_blackhole";
        gaiaHole.temperature(30000f);
        gaiaHole.accretionSpeed = 0.105f;
        gaiaHole.accretionScale = 1.75f;
        gaiaHole.accretionTwist = 3.5f;
        gaiaHole.bloomStrength = 0.35f;

        Panorama panorama = new Panorama(MOD_ID, "Gaia BH 1", starScape)
                .star(star)
                .planet(planet)
                .blackHole(gaiaHole)
                .thrust(ThrustRenderer.ThrustType.ION)
                .music(new PanoramaMusic("cosmos:panorama.cosmos").volume(0.8f).fade(4f, 3f, 1f));


        panorama.addScene(firstScene).addScene(secondScene).addScene(thirdScene);


        // ship paths, 4 vec3 each. tuned by eye
        panorama.addShip(Panorama.Ship.cycling(
                new Vec3(-8.5, 79.3, -8.2),
                new Vec3(7, -6.5, -7.5),
                new Vec3(-41.65, 121.05, -43.2),
                new Vec3(18.5, -5, 130.8)));

        panorama.addShip(Panorama.Ship.cycling(
                new Vec3(0, -95, 12.8),
                new Vec3(20.6, -48.35, -0.35),
                new Vec3(6.15, 3.05, -15.35),
                new Vec3(600.0, -30.0,75.0)));

        panorama.addShip(Panorama.Ship.cycling(
                new Vec3(16.5, 87.5, -6),
                new Vec3(-300.0,5, 0),
                new Vec3(-900,60.0, 81),
                new Vec3(-8.85, 0.3, 5)));

        return panorama;
    }
}