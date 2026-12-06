package net.distant.cosmos.api.ship.client;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// entity type id -> look, same id as the ShipBlueprint. register on the client before the renderers are used (client setup is fine)
public final class ShipLooks {

    private static final Map<ResourceLocation, ShipLook> BY_ENTITY_TYPE = new ConcurrentHashMap<>();

    private ShipLooks() {
    }

    public static void register(ResourceLocation entityTypeId, ShipLook look) {
        BY_ENTITY_TYPE.put(entityTypeId, look);
    }

    public static ShipLook of(EntityType<?> entityType) {
        ShipLook known = BY_ENTITY_TYPE.get(EntityType.getKey(entityType));
        return known != null ? known : ShipLook.standard();
    }

    public static ShipLook of(Spaceship spaceship) {
        return of(spaceship.getType());
    }
}
