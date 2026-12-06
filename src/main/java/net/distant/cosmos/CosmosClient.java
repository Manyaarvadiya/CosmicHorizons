package net.distant.cosmos;

import net.distant.cosmos.core.client.render.universe.MainRenderer;
import net.distant.cosmos.core.client.render.block.FlagRenderer;
import net.distant.cosmos.core.registry.CosmosBlockEntities;
import net.distant.cosmos.core.registry.CosmosEntities;
import net.distant.cosmos.core.registry.CosmosParticles;
import net.distant.cosmos.core.registry.CosmosShaders;
import net.distant.cosmos.api.ship.client.ShipClient;
import net.distant.cosmos.core.client.model.SpaceSuitModel;
import net.distant.cosmos.core.client.particle.weather.meteor.MeteorParticle;
import net.distant.cosmos.core.client.particle.weather.storm.StormContactParticle;
import net.distant.cosmos.core.client.particle.weather.storm.StormDustParticle;
import net.distant.cosmos.core.client.particle.weather.storm.StormMistParticle;
import net.distant.cosmos.core.client.render.entity.weather.meteor.MeteorShardRenderer;
import net.distant.cosmos.core.client.render.entity.weather.meteor.NullMeteorRenderer;
import net.distant.cosmos.core.client.render.entity.weather.storm.NullStormRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class CosmosClient {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ShipClient.registerRenderers(event);

        event.registerEntityRenderer(CosmosEntities.FALLING_METEOR.get(), NullMeteorRenderer::new);
        event.registerEntityRenderer(CosmosEntities.METEOR_SHARD.get(), MeteorShardRenderer::new);
        event.registerEntityRenderer(CosmosEntities.STORM.get(), NullStormRenderer::new);

        event.registerBlockEntityRenderer(CosmosBlockEntities.FLAG.get(), FlagRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CosmosParticles.METEOR_SMOKE.get(), sprites -> new MeteorParticle.Provider(sprites, MeteorParticle.Kind.SMOKE));
        event.registerSpriteSet(CosmosParticles.METEOR_FIRE.get(), sprites -> new MeteorParticle.Provider(sprites, MeteorParticle.Kind.FIRE));
        event.registerSpriteSet(CosmosParticles.METEOR_EMBER.get(), sprites -> new MeteorParticle.Provider(sprites, MeteorParticle.Kind.EMBER));

        event.registerSpriteSet(CosmosParticles.STORM_CONTACT.get(), StormContactParticle.Provider::new);
        event.registerSpriteSet(CosmosParticles.STORM_DUST.get(), StormDustParticle.Provider::new);
        event.registerSpriteSet(CosmosParticles.STORM_MIST.get(), StormMistParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SpaceSuitModel.LAYER_LOCATION, SpaceSuitModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        CosmosShaders.registerAll();
        MainRenderer.init();
        // it no longer uses the sky mrt for atmosphere
        // the new renderers for realio / vanillite can now be registered in similar fassion
    }
}
