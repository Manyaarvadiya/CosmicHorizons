package net.distant.cosmos.api.ship.client;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.client.render.ship.ShipRenderer;
import net.distant.cosmos.core.client.render.ship.ThrustRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

// client side half of a ship: which shard, which textures, which shader, where the thrusters sit. CLIENT ONLY, never touch this from common code
// custom shader has to keep the uniforms of ship/base (LightPosition, LightColor, PlanetLook, BoneTransforms) and the samplers Albedo / Normal / Emissive
public final class ShipLook {

    public static final String STANDARD_SHARD = "ship/t1";
    private static final String STANDARD_ALBEDO = "cosmos:textures/ship/steel/albedo.png";
    private static final String STANDARD_NORMAL = "cosmos:textures/ship/normal.png";
    private static final String STANDARD_EMISSIVE = "cosmos:textures/ship/steel/emissive.png";
    private static final String STANDARD_POD_BONE = "Rear";

    private static final ShipLook STANDARD = new Builder().build();

    private final String shardNamespace;
    private final String shardPath;
    private final String albedoTexture;
    private final String normalTexture;
    private final String emissiveTexture;
    private final String shaderNamespace;
    private final String shaderPath;
    private final String podBoneName;
    private final List<ShipRenderer.ThrustData> thrusters;

    private ShipLook(Builder builder) {
        this.shardNamespace = builder.shardNamespace;
        this.shardPath = builder.shardPath;
        this.albedoTexture = builder.albedoTexture;
        this.normalTexture = builder.normalTexture;
        this.emissiveTexture = builder.emissiveTexture;
        this.shaderNamespace = builder.shaderNamespace;
        this.shaderPath = builder.shaderPath;
        this.podBoneName = builder.podBoneName;
        this.thrusters = List.copyOf(builder.thrusters);
    }

    public static ShipLook standard() {
        return STANDARD;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String shardNamespace() {
        return shardNamespace;
    }

    public String shardPath() {
        return shardPath;
    }

    public ResourceLocation shardLocation() {
        return new ResourceLocation(shardNamespace, shardPath);
    }

    public String albedoTexture() {
        return albedoTexture;
    }

    public String normalTexture() {
        return normalTexture;
    }

    public String emissiveTexture() {
        return emissiveTexture;
    }

    public String shaderNamespace() {
        return shaderNamespace;
    }

    public String shaderPath() {
        return shaderPath;
    }

    // bone the landing pod / rear nozzles ride on, null when the model has none
    public String podBoneName() {
        return podBoneName;
    }

    public List<ShipRenderer.ThrustData> thrusters() {
        return thrusters;
    }

    public static final class Builder {

        private String shardNamespace = CosmosMod.MODID;
        private String shardPath = STANDARD_SHARD;
        private String albedoTexture = STANDARD_ALBEDO;
        private String normalTexture = STANDARD_NORMAL;
        private String emissiveTexture = STANDARD_EMISSIVE;
        private String shaderNamespace = CosmosMod.MODID;
        private String shaderPath = CosmosShader.SHIP_BASE.path();
        private String podBoneName = STANDARD_POD_BONE;
        private final List<ShipRenderer.ThrustData> thrusters = new ArrayList<>();

        private Builder() {
        }

        // namespace is the addon's, the shard file sits in assets/<namespace>/soul/buffers/shards/<path>.shard
        public Builder shard(String namespace, String path) {
            this.shardNamespace = namespace;
            this.shardPath = path;
            return this;
        }

        public Builder textures(String albedo, String normal, String emissive) {
            this.albedoTexture = albedo;
            this.normalTexture = normal;
            this.emissiveTexture = emissive;
            return this;
        }

        public Builder shader(String namespace, String path) {
            this.shaderNamespace = namespace;
            this.shaderPath = path;
            return this;
        }

        public Builder podBone(String boneName) {
            this.podBoneName = boneName;
            return this;
        }

        // positions are in model pixels (16 per block of model, the ship scale is applied on top), rotation in degrees like the old lists
        public Builder thruster(Vec3 position, Vec3 rotation, Vec3 scale, ThrustRenderer.ThrustType type) {
            thrusters.add(new ShipRenderer.ThrustData(position, rotation, scale, type, 1f));
            return this;
        }

        // brake nozzle: does not ride on the pod and only lights up while reversing
        public Builder reverseThruster(Vec3 position, Vec3 rotation, Vec3 scale, ThrustRenderer.ThrustType type) {
            thrusters.add(new ShipRenderer.ThrustData(position, rotation, scale, type, 1f, true));
            return this;
        }

        public Builder thrusters(List<ShipRenderer.ThrustData> ready) {
            thrusters.addAll(ready);
            return this;
        }

        public ShipLook build() {
            return new ShipLook(this);
        }
    }
}
