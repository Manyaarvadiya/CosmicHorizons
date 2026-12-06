package net.distant.cosmos.core.client.render.entity.ship;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.ship.client.ShipLook;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.client.render.ship.ThrustRenderer;
import net.minecraft.world.phys.Vec3;

// client half of SteelShip. spelled out on purpose (the defaults are the same), so it reads as the example for a custom ship
public final class SteelShipLook {

    private static final Vec3 THRUSTER_ROTATION = new Vec3(-90, 0, 0);
    private static final Vec3 REVERSE_THRUSTER_ROTATION = new Vec3(90, 0, 0);
    private static final Vec3 THRUSTER_SCALE = new Vec3(0.98, 4.5, 1.525);

    private SteelShipLook() {
    }

    public static ShipLook create() {
        return ShipLook.builder()
                .shard(CosmosMod.MODID, "ship/t1")
                .textures("cosmos:textures/ship/steel/albedo.png", "cosmos:textures/ship/normal.png", "cosmos:textures/ship/steel/emissive.png")
                .shader(CosmosMod.MODID, CosmosShader.SHIP_BASE.path())
                .podBone("Rear")
                .thruster(new Vec3(-16.5, 8, 24), THRUSTER_ROTATION, THRUSTER_SCALE, ThrustRenderer.ThrustType.ION)
                .thruster(new Vec3(16.5, 8, 24), THRUSTER_ROTATION, THRUSTER_SCALE, ThrustRenderer.ThrustType.ION)
                .reverseThruster(new Vec3(-16.5, 8, -24), REVERSE_THRUSTER_ROTATION, THRUSTER_SCALE, ThrustRenderer.ThrustType.ION)
                .reverseThruster(new Vec3(16.5, 8, -24), REVERSE_THRUSTER_ROTATION, THRUSTER_SCALE, ThrustRenderer.ThrustType.ION)
                .build();
    }
}
