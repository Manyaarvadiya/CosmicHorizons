package net.distant.cosmos.api.ship;

import net.distant.cosmos.core.ship.controller.AdvancedController;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.distant.cosmos.core.ship.hull.HullBox;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// everything the common side needs to know about one kind of ship. Spaceship asks this instead of being subclassed for every model
// the look (model, textures, thrusters) is client only and lives in ShipLook, same entity type id
public final class ShipBlueprint {

    private static final float LANDED_HULL_FROM = 0.5F;
    private static final ShipBlueprint STANDARD = new Builder().build();

    private final float modelScale;
    private final List<HullBox> flightHull;
    private final List<HullBox> landedHull;
    private final float landedHullFromLevel;
    private final Vector3f seatOffset;
    private final Vector3f exitOffset;
    private final double thrustAcceleration;
    private final double maxSpaceSpeed;
    private final int maxPassengers;
    private final Supplier<SpaceshipController> controllerFactory;
    private final Supplier<ItemStack> packedStack;

    private ShipBlueprint(Builder builder) {
        this.modelScale = builder.modelScale;
        this.flightHull = scaled(builder.flightHull, builder.modelScale);
        // no landed hull given means the gear does not change the shape
        this.landedHull = builder.landedHull.isEmpty() ? this.flightHull : scaled(builder.landedHull, builder.modelScale);
        this.landedHullFromLevel = builder.landedHullFromLevel;
        this.seatOffset = new Vector3f(builder.seatOffset);
        this.exitOffset = builder.exitOffset == null ? null : new Vector3f(builder.exitOffset);
        this.thrustAcceleration = builder.thrustAcceleration;
        this.maxSpaceSpeed = builder.maxSpaceSpeed;
        this.maxPassengers = builder.maxPassengers;
        this.controllerFactory = builder.controllerFactory;
        this.packedStack = builder.packedStack;
    }

    public static ShipBlueprint standard() {
        return STANDARD;
    }

    public static Builder builder() {
        return new Builder();
    }

    private static List<HullBox> scaled(List<float[]> modelBoxes, float scale) {
        List<HullBox> boxes = new ArrayList<>(modelBoxes.size());
        for (float[] box : modelBoxes) {
            boxes.add(HullBox.ofModel(box[0], box[1], box[2], box[3], box[4], box[5], scale));
        }
        return List.copyOf(boxes);
    }

    public float modelScale() {
        return modelScale;
    }

    // empty means "use the one box fallback of Spaceship"
    public List<HullBox> hullFor(float landingLevel) {
        return landingLevel >= landedHullFromLevel ? landedHull : flightHull;
    }

    public Vector3f seatOffset() {
        return new Vector3f(seatOffset);
    }

    // null means "above the bounding box", Spaceship works that out
    public Vector3f exitOffset() {
        return exitOffset == null ? null : new Vector3f(exitOffset);
    }

    public double thrustAcceleration() {
        return thrustAcceleration;
    }

    public double maxSpaceSpeed() {
        return maxSpaceSpeed;
    }

    public int maxPassengers() {
        return maxPassengers;
    }

    public SpaceshipController newController() {
        return controllerFactory.get();
    }

    // null when the ship has no item to shift click back into
    public ItemStack newPackedStack() {
        return packedStack == null ? null : packedStack.get();
    }

    public static final class Builder {

        private float modelScale = 1.0F;
        private final List<float[]> flightHull = new ArrayList<>();
        private final List<float[]> landedHull = new ArrayList<>();
        private float landedHullFromLevel = LANDED_HULL_FROM;
        private final Vector3f seatOffset = new Vector3f();
        private Vector3f exitOffset = null;
        private double thrustAcceleration = 0.055D;
        private double maxSpaceSpeed = 2.8D;
        private int maxPassengers = 1;
        private Supplier<SpaceshipController> controllerFactory = AdvancedController::new;
        private Supplier<ItemStack> packedStack = null;

        private Builder() {
        }

        public Builder modelScale(float modelScale) {
            this.modelScale = modelScale;
            return this;
        }

        // numbers straight out of the model editor, the model scale is applied when it is built so set it in any order
        public Builder hullBox(float centerX, float centerY, float centerZ, float halfX, float halfY, float halfZ) {
            flightHull.add(new float[]{centerX, centerY, centerZ, halfX, halfY, halfZ});
            return this;
        }

        public Builder landedHullBox(float centerX, float centerY, float centerZ, float halfX, float halfY, float halfZ) {
            landedHull.add(new float[]{centerX, centerY, centerZ, halfX, halfY, halfZ});
            return this;
        }

        public Builder landedHullFromLevel(float landingLevel) {
            this.landedHullFromLevel = landingLevel;
            return this;
        }

        public Builder seat(float seatX, float seatY, float seatZ) {
            this.seatOffset.set(seatX, seatY, seatZ);
            return this;
        }

        public Builder exit(float exitX, float exitY, float exitZ) {
            this.exitOffset = new Vector3f(exitX, exitY, exitZ);
            return this;
        }

        public Builder thrust(double thrustAcceleration, double maxSpaceSpeed) {
            this.thrustAcceleration = thrustAcceleration;
            this.maxSpaceSpeed = maxSpaceSpeed;
            return this;
        }

        public Builder maxPassengers(int maxPassengers) {
            this.maxPassengers = maxPassengers;
            return this;
        }

        // a ship with its own handling gives its own controller here, AdvancedController is the normal one
        public Builder controller(Supplier<SpaceshipController> controllerFactory) {
            this.controllerFactory = controllerFactory;
            return this;
        }

        public Builder packedStack(Supplier<ItemStack> packedStack) {
            this.packedStack = packedStack;
            return this;
        }

        // for ShipDefinition, the item does not exist yet when the blueprint is written, so it fills this in afterwards
        Builder packedStackIfMissing(Supplier<ItemStack> packedStack) {
            if (this.packedStack == null) this.packedStack = packedStack;
            return this;
        }

        public ShipBlueprint build() {
            return new ShipBlueprint(this);
        }
    }
}
