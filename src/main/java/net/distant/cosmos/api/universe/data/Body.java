package net.distant.cosmos.api.universe.data;
import net.distant.cosmos.api.universe.data.sky.Sky;
import net.distant.cosmos.api.universe.render.Renderable;

// higher documentation will be covered later when fix - making the editor
public abstract class Body implements Renderable {

    public enum Kind { STAR, PLANET, BLACKHOLE }

    public final Kind kind;

    public String name;
    public String path;
    public String parent;

    public Model model = new Model();
    public Info info = new Info();

    public String dimensionId;
    public float dimensionGravity = Defaults.DIMENSION_GRAVITY;
    public float dimensionEscapeRadius = Defaults.DIMENSION_ESCAPE_RADIUS;
    public Sky sky;

    protected Body(Kind kind){
        this.kind = kind;
    }

    public boolean isPlayable() {
        return dimensionId != null;
    }

    public boolean hasSky(){
        return sky != null;
    }

    public boolean hasParent() {
        return parent != null && !parent.isEmpty();
    }

    @Override
    public Model model() {
        return model;
    }


    @Override
    public String dimensionId(){
        return dimensionId;
    }
}