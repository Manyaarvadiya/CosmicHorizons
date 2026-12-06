package net.distant.cosmos.core.client.render.universe.body.light;

import net.distant.cosmos.api.universe.data.StarScape;
import org.joml.Vector3f;


public final class BodyLight {
    public static final BodyLight DEFAULT = new BodyLight();

    private Vector3f position;
    private Vector3f color;

    public BodyLight(){
        this(new Vector3f(0), new Vector3f(1));
    }

    public BodyLight(Vector3f position, Vector3f color) {
        this.position = position;
        this.color = color;
    }
    public static BodyLight at(Vector3f position) {
        return new BodyLight(position, DEFAULT.color);
    }
    public static Vector3f positionOf(StarScape starScape) {
        if(starScape != null && !starScape.stars().isEmpty()){
            return new Vector3f(starScape.stars().get(0).model.position);
        }
        return new Vector3f(0);
    }


    public BodyLight set(Vector3f position, Vector3f color) {
        this.position = position;
        this.color = color;
        return this;
    }

    public Vector3f position() {
        return position;
    }

    public Vector3f color() {
        return color;
    }
}