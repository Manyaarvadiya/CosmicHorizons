package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;
import org.joml.Vector3f;
// higher documentation will be covered later when fix - making the editor
public class BlackHole extends Body {

    // temp is same as the Star
    // pre allows you to set the colors manually
    // idk what i was feeling today to add warp but its there now - its the blackhole with no disc
    public enum ColorMode { TEMP, PRE, WARP }

    public ColorMode colorMode = ColorMode.TEMP;
    public float temperatureK = Defaults.BLACKHOLE_TEMPERATURE_K;
    public Vector3f accretionInnerColor; // inner gradient color
    public Vector3f accretionMiddleColor; // middle gradient color
    public Vector3f accretionOuterColor; // outermost gradient color
    public Vector3f bloomColor; // very subtle bloom - diffrent from actual bloom

    public float accretionSpeed = Defaults.BLACKHOLE_ACCRETION_SPEED; // how fast the disc spins
    public float accretionScale = Defaults.BLACKHOLE_ACCRETION_SCALE; // how big the blackhole is compared to the disc
    public float accretionTwist = Defaults.BLACKHOLE_ACCRETION_TWIST; // how warped the disc is
    public float bloomStrength = Defaults.BLACKHOLE_BLOOM_STRENGTH; // strength of the custom bloom

    public BlackHole(){
        super(Kind.BLACKHOLE);
    }

    public BlackHole temperature(float kelvin){
        colorMode = ColorMode.TEMP;
        temperatureK = kelvin;
        accretionInnerColor = accretionMiddleColor = accretionOuterColor = bloomColor = null;
        return this;
    }

    public BlackHole colors(Vector3f inner, Vector3f middle, Vector3f outer, Vector3f bloom) {
        colorMode = ColorMode.PRE;
        accretionInnerColor = inner != null ? inner : new Vector3f(Defaults.BLACKHOLE_INNER_COLOR);
        accretionMiddleColor = middle != null ? middle : new Vector3f(Defaults.BLACKHOLE_MIDDLE_COLOR);
        accretionOuterColor = outer != null ? outer : new Vector3f(Defaults.BLACKHOLE_OUTER_COLOR);
        bloomColor = bloom != null ? bloom : new Vector3f(Defaults.BLACKHOLE_BLOOM_COLOR);
        return this;
    }

    public BlackHole warp(){
        colorMode = ColorMode.WARP;
        temperatureK = 0;
        accretionInnerColor = accretionMiddleColor = accretionOuterColor = bloomColor = null;
        accretionSpeed= 0;
        accretionScale = 0;
        accretionTwist = 0;
        bloomStrength = 0;
        return this;
    }

    public boolean isTemperatureMode() {
        return colorMode == ColorMode.TEMP;
    }

    public boolean isWarpMode() {
        return colorMode == ColorMode.WARP;
    }

    @Override
    public void render(RenderData renderData) {
        BodyRenderers.BLACK_HOLE.render(this, renderData);
    }
}