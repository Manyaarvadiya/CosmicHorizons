package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Star extends Body {

    // temp allows you to pick a temperature derive color in kelvin - they are make way values
    // min 700 and max 30000
    // pre allows you to choose color precisely
    public enum ColorMode { TEMP, PRE }

    public ColorMode colorMode = ColorMode.TEMP;
    public float temperatureK = Defaults.STAR_TEMPERATURE_K;
    public Vector3f rim; // the color of the rim between outer bloom and core
    public Vector3f core; // color of the main sphere
    public Vector3f bloom; // color of well bloom
    public float luminosity = Defaults.STAR_LUMINOSITY; // never go past 1.56 or it will get ugly

    public Star() {
        super(Kind.STAR);
    }

    public Star temperature(float kelvin) {
        colorMode = ColorMode.TEMP;
        temperatureK = kelvin;
        rim = core = bloom = null;
        return this;
    }

    public Star colors(Vector3f sun, Vector3f inner, Vector3f bloom) {
        colorMode=ColorMode.PRE;
        rim = sun != null ? sun : new Vector3f(Defaults.STAR_SUN_COLOR);
        core =inner != null ? inner : new Vector3f(Defaults.STAR_INNER_COLOR);
        this.bloom = bloom != null ? bloom : new Vector3f(Defaults.STAR_BLOOM_COLOR);
        return this;
    }

    public boolean isTemperatureMode(){
        return colorMode == ColorMode.TEMP;
    }

    @Override
    public void render(RenderData renderData){
        BodyRenderers.STAR.render(this, renderData);
    }
}