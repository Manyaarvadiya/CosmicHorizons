package net.distant.cosmos.api.ship;

import net.distant.cosmos.api.ship.client.ShipLook;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

// made this so grillo can add a ship without copying half the mod. one builder, and the entity type, blueprint (hull, seat, controller, thrust),
// look (model, textures, shader, thrusters) and the spawn item all come out of it. only thing left by hand is ShipClient.registerRenderers:
//
//   public static final ShipDefinition.Registered<BasicSpaceship> MY_SHIP = ShipDefinition.builder("mymod", "my_ship", BasicSpaceship::new)
//           .size(1, 2)
//           .blueprint(ShipBlueprint.builder().modelScale(1.0F).hullBox(...).seat(...).controller(MyController::new))
//           .look(() -> MyShipLook.create())
//           .item("my_ship_item", new Item.Properties().stacksTo(1), 3.0)
//           .register(ENTITIES, ITEMS);
//
// call register from the mod constructor (a static field in a class you touch there works), before the registries fire
public final class ShipDefinition<S extends Spaceship> {

    private static final List<Registered<?>> ALL = new CopyOnWriteArrayList<>();

    private final String modId;
    private final String name;
    private final EntityType.EntityFactory<S> factory;
    private float width = 1.0F;
    private float height = 2.0F;
    private int trackingRange = 16;
    private ShipBlueprint.Builder blueprint = ShipBlueprint.builder();
    private Supplier<ShipLook> lookFactory = null;
    private String itemName = null;
    private Item.Properties itemProperties = null;
    private double spawnDistance = 3.0D;

    private ShipDefinition(String modId, String name, EntityType.EntityFactory<S> factory) {
        this.modId = modId;
        this.name = name;
        this.factory = factory;
    }

    // name is the entity type path, the blueprint and the look are keyed by modId:name
    public static <S extends Spaceship> ShipDefinition<S> builder(String modId, String name, EntityType.EntityFactory<S> factory) {
        return new ShipDefinition<>(modId, name, factory);
    }

    // vanilla hitbox of the entity, the real collision is the hull in the blueprint
    public ShipDefinition<S> size(float width, float height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public ShipDefinition<S> trackingRange(int chunks) {
        this.trackingRange = chunks;
        return this;
    }

    public ShipDefinition<S> blueprint(ShipBlueprint.Builder blueprint) {
        this.blueprint = blueprint;
        return this;
    }

    // client only, the lambda is not run on a dedicated server. build the ShipLook in a client class and call it from here
    // (same reason forge tells you to keep client code out of common classes)
    public ShipDefinition<S> look(Supplier<ShipLook> lookFactory) {
        this.lookFactory = lookFactory;
        return this;
    }

    // adds a spawn item, and the blueprint packs the ship back into it on shift click unless you set packedStack yourself
    public ShipDefinition<S> item(String itemName, Item.Properties itemProperties, double spawnDistance) {
        this.itemName = itemName;
        this.itemProperties = itemProperties;
        this.spawnDistance = spawnDistance;
        return this;
    }

    public Registered<S> register(DeferredRegister<EntityType<?>> entities, DeferredRegister<Item> items) {
        ResourceLocation id = new ResourceLocation(modId, name);

        RegistryObject<EntityType<S>> entityType = entities.register(name, () -> EntityType.Builder
                .<S>of(factory, MobCategory.MISC)
                .sized(width, height)
                .clientTrackingRange(trackingRange)
                .setUpdateInterval(1)
                .fireImmune()
                .build(id.toString()));

        RegistryObject<Item> item = null;
        if (itemName != null) {
            double distance = spawnDistance;
            Item.Properties properties = itemProperties;
            item = items.register(itemName, () -> new ShipItem(properties, entityType::get, distance));
            RegistryObject<Item> packedItem = item;
            blueprint.packedStackIfMissing(() -> new ItemStack(packedItem.get()));
        }

        ShipBlueprints.register(id, blueprint.build());

        Registered<S> done = new Registered<>(id, entityType, item, lookFactory);
        ALL.add(done);
        return done;
    }

    // every ship registered through a definition, ShipClient walks this to hook up renderers and looks
    public static List<Registered<?>> registered() {
        return Collections.unmodifiableList(ALL);
    }

    public static final class Registered<S extends Spaceship> {

        private final ResourceLocation id;
        private final RegistryObject<EntityType<S>> entityType;
        private final RegistryObject<Item> item;
        private final Supplier<ShipLook> lookFactory;

        private Registered(ResourceLocation id, RegistryObject<EntityType<S>> entityType, RegistryObject<Item> item, Supplier<ShipLook> lookFactory) {
            this.id = id;
            this.entityType = entityType;
            this.item = item;
            this.lookFactory = lookFactory;
        }

        public ResourceLocation id() {
            return id;
        }

        public RegistryObject<EntityType<S>> entityType() {
            return entityType;
        }

        public RegistryObject<Item> item() {
            if (item == null) throw new IllegalStateException("ship " + id + " was defined without an item");
            return item;
        }

        // null when the definition has no look, the ship then draws with ShipLook.standard()
        public Supplier<ShipLook> lookFactory() {
            return lookFactory;
        }
    }
}
