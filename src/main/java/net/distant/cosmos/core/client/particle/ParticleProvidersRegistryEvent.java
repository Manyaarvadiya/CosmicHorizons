package net.distant.cosmos.core.client.particle;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.particle.provider.RedstoneFallParticleProvider;
import net.distant.cosmos.core.client.particle.provider.ShimmerParticleProvider;
import net.distant.cosmos.core.client.particle.provider.ThrusterParticleProvider;
import net.distant.cosmos.core.registry.CosmosParticles;
import net.distant.cosmos.core.client.particle.provider.DustStormParticleProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public class ParticleProvidersRegistryEvent {
    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(CosmosParticles.SHIMMER.get(), ShimmerParticleProvider::new);
        event.registerSpriteSet(CosmosParticles.REDSTONE_FALL.get(), RedstoneFallParticleProvider::new);
        event.registerSpriteSet(CosmosParticles.DUST_STORM.get(), DustStormParticleProvider::new);
        event.registerSpriteSet(CosmosParticles.THRUSTER.get(), ThrusterParticleProvider::new);
    }
}
