package net.distant.cosmos.api.ship;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// entity type id -> blueprint. register from your mod constructor (or a static block of your ship class), befor the first ship is created
public final class ShipBlueprints {

    private static final Map<ResourceLocation, ShipBlueprint> BY_ENTITY_TYPE = new ConcurrentHashMap<>();

    private ShipBlueprints() {
    }

    public static void register(ResourceLocation entityTypeId, ShipBlueprint blueprint) {
        BY_ENTITY_TYPE.put(entityTypeId, blueprint);
    }

    public static ShipBlueprint of(EntityType<?> entityType) {
        ShipBlueprint known = BY_ENTITY_TYPE.get(EntityType.getKey(entityType));
        return known != null ? known : ShipBlueprint.standard();
    }
}
