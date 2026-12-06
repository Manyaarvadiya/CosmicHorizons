package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.entity.weather.meteor.FallingMeteorEntity;
import net.distant.cosmos.core.entity.weather.meteor.MeteorShardEntity;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class CosmosEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CosmosMod.MODID);

    public static final RegistryObject<EntityType<FallingMeteorEntity>> FALLING_METEOR = ENTITIES.register(
            "falling_meteor",
            () -> EntityType.Builder
                    .<FallingMeteorEntity>of(FallingMeteorEntity::new, MobCategory.MISC)
                    .sized(2.0f, 2.0f)
                    .setTrackingRange(512)
                    .setUpdateInterval(1)
                    .fireImmune()
                    .build(CosmosMod.MODID + ":falling_meteor")
    );

    public static final RegistryObject<EntityType<MeteorShardEntity>> METEOR_SHARD = ENTITIES.register(
            "meteor_shard",
            () -> EntityType.Builder
                    .<MeteorShardEntity>of(MeteorShardEntity::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f)
                    .setTrackingRange(192)
                    .setUpdateInterval(1)
                    .fireImmune()
                    .build(CosmosMod.MODID + ":meteor_shard")
    );

    public static final RegistryObject<EntityType<StormEntity>> STORM = ENTITIES.register(
            "storm",
            () -> EntityType.Builder
                    .<StormEntity>of(StormEntity::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .setTrackingRange(64)
                    .setUpdateInterval(1)
                    .fireImmune()
                    .noSummon()
                    .build(CosmosMod.MODID + ":storm")
    );
}
