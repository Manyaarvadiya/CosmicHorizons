package net.distant.cosmos.api.universe.render.panorama;

import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.core.client.render.ship.ThrustRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Panorama {

    public final String modId;
    public final String name;
    public final StarScape scape;

    public Star star;
    public Planet planet;
    public Planet moon;
    public BlackHole hole;
    public PanoramaMusic music;

    public ThrustRenderer.ThrustType thrustType=ThrustRenderer.ThrustType.ION;
    public float shipScale = 1.25f;

    private final List<Scene> scenes = new ArrayList<>();
    private final List<Ship> ships = new ArrayList<>();

    public Panorama(String modId, String name, StarScape scape) {
        if (modId == null || modId.isEmpty()) throw new IllegalArgumentException("panorama needs a mod id");
        this.modId = modId;
        this.name = name;
        this.scape = scape;
    }

    public Panorama star(Star star) {
        this.star = star;
        return this;
    }
    public Panorama planet(Planet planet) {
        this.planet=planet;
        return this;
    }

    public Panorama moon(Planet moon) {
        this.moon = moon;
        return this;
    }

    public Panorama blackHole(BlackHole hole) {
        this.hole = hole;
        return this;
    }

    public Panorama music(PanoramaMusic music) {
        this.music = music;
        return this;
    }

    public Panorama thrust(ThrustRenderer.ThrustType type) {
        this.thrustType= type;
        return this;
    }

    public Panorama shipScale(float scale) {
        this.shipScale = scale;
        return this;
    }

    public Panorama addScene(Scene scene) {
        scenes.add(scene);
        return this;
    }

    public Panorama addShip(Ship ship) {
        ships.add(ship);
        return this;
    }
    public List<Scene> scenes() { return scenes; }
    public List<Ship> ships() { return ships; }

    public int sceneCount() { return scenes.size(); }
    public int shipCount() { return ships.size(); }

    public Scene scene(int sceneIndex) {
        if (sceneIndex < 0 || sceneIndex >= scenes.size()) return null;
        return scenes.get(sceneIndex);
    }

    public Ship ship(int shipIndex) {
        if (shipIndex < 0 || shipIndex >= ships.size()) return null;
        return ships.get(shipIndex);
    }

    public boolean isRenderable() {
        return scape != null && !scenes.isEmpty();
    }

    // one camera angle with the positions of everyting in it
    public static class Scene {
        public final float baseYawRad;
        public final float basePitchRad;

        public final Vector3f starPosition;
        public final Vector3f starRotation;

        public final float starScale;
        public final float starTemperatureK;
        public final float starLuminosity;

        public final Vector3f planetPosition;
        public final Vector3f planetRotation;
        public final float planetScale;

        public final Vector2f[] ringScales;
        public final int[] ringParticleCounts;

        public Vector3f blackHolePosition = new Vector3f();
        public Vector3f blackHoleRotation = new Vector3f();
        public float blackHoleScale = 0f;
        public boolean blackHoleVisible = false;

        public Vector3f moonPosition = new Vector3f();
        public Vector3f moonRotation = new Vector3f();
        public float moonScale = 0f;
        public boolean moonVisible = false;

        public Scene(float baseYawDeg, float basePitchDeg,
                     Vector3f starPosition, Vector3f starRotation, float starScale, float starTemperatureK, float starLuminosity,
                     Vector3f planetPosition, Vector3f planetRotation, float planetScale, Vector2f ringScale,
                     int ringParticleCount) {
            this(baseYawDeg, basePitchDeg, starPosition, starRotation, starScale, starTemperatureK, starLuminosity,
                    planetPosition, planetRotation, planetScale,
                    new Vector2f[]{ ringScale }, new int[]{ ringParticleCount });
        }

        public Scene(float baseYawDeg, float basePitchDeg,
                     Vector3f starPosition, Vector3f starRotation, float starScale, float starTemperatureK, float starLuminosity,
                     Vector3f planetPosition, Vector3f planetRotation, float planetScale, Vector2f[] ringScales,
                     int[] ringParticleCounts){
            if (ringScales.length != ringParticleCounts.length) {
                throw new IllegalArgumentException("ringScales and ringParticleCounts must be the same length");
            }
            this.baseYawRad = (float) Math.toRadians(baseYawDeg);
            this.basePitchRad = (float) Math.toRadians(basePitchDeg);
            this.starPosition = starPosition;
            this.starRotation = starRotation;
            this.starScale = starScale;

            this.starTemperatureK = starTemperatureK;
            this.starLuminosity = starLuminosity;
            this.planetPosition = planetPosition;
            this.planetRotation = planetRotation;
            this.planetScale = planetScale;
            this.ringScales = ringScales;
            this.ringParticleCounts = ringParticleCounts;
        }

        public int ringCount() { return ringScales.length; }

        // out of range reuses the last ring, so scenes with fewer rings still work
        public Vector2f ringScale(int ringIndex) {
            return ringIndex < ringScales.length ? ringScales[ringIndex] : ringScales[ringScales.length-1];
        }

        public int ringParticleCount(int ringIndex) {
            return ringIndex < ringParticleCounts.length ? ringParticleCounts[ringIndex] : ringParticleCounts[ringParticleCounts.length - 1];
        }

        public Scene withMoon(Vector3f scenePosition, Vector3f rot, float scale) {
            this.moonPosition = scenePosition;
            this.moonRotation = rot;
            this.moonScale = scale;
            this.moonVisible = true;
            return this;
        }
        public Scene withBlackHole(Vector3f scenePosition, Vector3f rot, float scale) {
            this.blackHolePosition = scenePosition;
            this.blackHoleRotation = rot;
            this.blackHoleScale =scale;
            this.blackHoleVisible = true;
            return this;
        }

        // yaw and pitch to face a camera relative point plus an offset
        public static float[] lookAtYawPitch(Vector3f tgtCamRelPos, float yawOffsetDeg, float pitchOffsetDeg) {
            float towardX = tgtCamRelPos.x;
            float towardY = tgtCamRelPos.y;
            float towardZ = tgtCamRelPos.z;
            float flat = (float)Math.sqrt(towardX*towardX + towardZ*towardZ);
            // forward is -z so its atan2(x, -z)
            float yaw = (float)Math.atan2(towardX, -towardZ);
            float pitch = (float) -Math.atan2(towardY, flat);
            yaw += (float) Math.toRadians(yawOffsetDeg);
            pitch += (float)Math.toRadians(pitchOffsetDeg);
            return new float[]{ yaw, pitch };
        }

        // returns forward, right, up in that order (not right, up, forward), mixed me up before
        public static Vector3f[] cameraBasis(float yawRad, float pitchRad) {
            Matrix4f orientation = new Matrix4f().rotateY(-yawRad).rotateX(-pitchRad);
            Vector3f right=orientation.transformDirection(new Vector3f(1f, 0f, 0f));
            Vector3f upDirection = orientation.transformDirection(new Vector3f(0f, 1f, 0f));
            Vector3f forward=orientation.transformDirection(new Vector3f(0f, 0f, -1f));
            return new Vector3f[]{ forward,right, upDirection };
        }

        public static Vector3f cameraRelative(float yawRad, float pitchRad,
                                              float rightUnits, float upUnits, float forwardUnits) {
            Vector3f[] basis = cameraBasis(yawRad, pitchRad);
            return new Vector3f(basis[1]).mul(rightUnits)
                    .add(new Vector3f(basis[2]).mul(upUnits))
                    .add(new Vector3f(basis[0]).mul(forwardUnits));
        }

        // wraps to -180 to 180
        public static float wrapDeg(float deg){
            float wrapped = (deg + 180f) % 360f;
            if(wrapped < 0f) wrapped += 360f;
            return wrapped - 180f;
        }

        // keeps the yaw continuous so it doesnt spin the long way round
        public static float unwrapYawDeg(float previousDeg, float deg) {
            return previousDeg + wrapDeg(deg - previousDeg);
        }
    }

    // next scene just moves to the next scene
    // switch panorama does that until the last scene and then switches to the target mod panorama
    public enum ShipAction { NEXT_SCENE, SWITCH_PANORAMA }

    // the ship in the menu - position, rotation and visibility are stored per scene
    public static class Ship {
        private final Vec3[] rotationPerScene;
        private final Vec3[] positionPerScene;
        private final boolean[] visiblePerScene;
        public final ShipAction action;
        public final String targetModId;

        private Ship(Vec3[] rotationPerScene, Vec3[] positionPerScene, boolean[] visiblePerScene,
                     ShipAction action, String targetModId) {
            this.rotationPerScene = rotationPerScene;
            this.positionPerScene = positionPerScene;
            this.visiblePerScene = visiblePerScene;
            this.action = action;
            this.targetModId = targetModId;
        }

        // same rotation for every scene, one posistion per scene
        public static Ship cycling(Vec3 rot, Vec3... positionPerScene){
            Vec3[] rotations = new Vec3[positionPerScene.length];
            boolean[] visible = new boolean[positionPerScene.length];
            Arrays.fill(rotations, rot);
            Arrays.fill(visible, true);
            return new Ship(rotations, positionPerScene, visible, ShipAction.NEXT_SCENE, null);
        }

        public static Ship switching(String targetModId, Vec3 rot, Vec3... positionPerScene) {
            Vec3[] rotations = new Vec3[positionPerScene.length];
            boolean[] visible = new boolean[positionPerScene.length];
            Arrays.fill(rotations, rot);
            Arrays.fill(visible,true);
            return new Ship(rotations, positionPerScene, visible, ShipAction.SWITCH_PANORAMA, targetModId);
        }

        public static Ship perScene(Vec3[] positionPerScene, Vec3[] rotationPerScene) {
            return perScene(positionPerScene, rotationPerScene, ShipAction.NEXT_SCENE, null);
        }

        public static Ship perScene(Vec3[] positionPerScene, Vec3[] rotationPerScene,
                                    ShipAction action, String targetModId){

            if (positionPerScene.length != rotationPerScene.length) {
                throw new IllegalArgumentException("positionPerScene and rotationPerScene must be the same length");
            }

            boolean[] visible=new boolean[positionPerScene.length];
            Arrays.fill(visible, true);
            return new Ship(rotationPerScene, positionPerScene, visible, action, targetModId);
        }

        public static Ship onlyInScene(int sceneIndex, int totalScenes, Vec3 scenePosition, Vec3 rot) {
            return onlyInScene(sceneIndex, totalScenes, scenePosition, rot, ShipAction.NEXT_SCENE, null);
        }

        public static Ship onlyInScene(int sceneIndex, int totalScenes, Vec3 scenePosition, Vec3 rot,
                                       ShipAction action, String targetModId) {
            Vec3[] positions = new Vec3[totalScenes];
            Vec3[] rotations=new Vec3[totalScenes];

            boolean[] visible = new boolean[totalScenes];
            Arrays.fill(positions, scenePosition);
            Arrays.fill(rotations, rot);
            // everything stays false except this one scene
            visible[sceneIndex] = true;
            return new Ship(rotations, positions, visible, action, targetModId);
        }

        // this will be useful later ofc
        public Vec3 posForScene(int sceneIndex) {
            if (sceneIndex < 0 || sceneIndex >= positionPerScene.length) return positionPerScene[0];
            return positionPerScene[sceneIndex];
        }

        public Vec3 rotationForScene(int sceneIndex) {
            if (sceneIndex < 0 || sceneIndex >= rotationPerScene.length) {
                return rotationPerScene[0];
            }
            return rotationPerScene[sceneIndex];
        }

        public boolean visibleInScene(int sceneIndex) {
            if(sceneIndex < 0 || sceneIndex >= visiblePerScene.length) return false;
            return visiblePerScene[sceneIndex];
        }

        public int sceneCount() { return positionPerScene.length; }
        public void setPosForScene(int sceneIndex, Vec3 scenePosition) {
            if(sceneIndex < 0 || sceneIndex >= positionPerScene.length) return;
            positionPerScene[sceneIndex] = scenePosition;
        }

        public void setRotationForScene(int sceneIndex, Vec3 rot){
            if(sceneIndex < 0 || sceneIndex >= rotationPerScene.length) return;
            rotationPerScene[sceneIndex] = rot;
        }
        public void setVisibleInScene(int sceneIndex, boolean visible) {
            if(sceneIndex < 0 || sceneIndex >= visiblePerScene.length) return;
            visiblePerScene[sceneIndex] = visible;
        }
    }
}