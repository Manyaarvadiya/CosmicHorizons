package net.distant.cosmos;

import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.registry.*;
import net.distant.cosmos.core.ship.SteelShip;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("cosmos")
public class CosmosMod {
    public static final Logger LOGGER = LogManager.getLogger(CosmosMod.class);
    public static final String MODID = "cosmos";

    public CosmosMod() {
        MinecraftForge.EVENT_BUS.register(this);
		final ModLoadingContext modLoadingContext = ModLoadingContext.get();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        CosmosNetworkHandler.register();
        LOGGER.info("[CosmosMod] Network registered.");


        // registers the steel ship (entity type, item, blueprint) before the registers are handed to the bus
        SteelShip.init();
        CosmosBlocks.BLOCKS.register(bus);
        CosmosBlockEntities.BLOCK_ENTITIES.register(bus);
        CosmosItems.ITEMS.register(bus);
        CosmosEntities.ENTITIES.register(bus);
        CosmosParticles.PARTICLES.register(bus);
        CosmosEffects.EFFECTS.register(bus);
        CosmosSounds.SOUNDS.register(bus);
        CosmosTabs.REGISTRY.register(bus);
        CosmosDensityFunctions.register(bus);
        CosmosFeatures.register(bus);

        bus.addListener(this::registerCapabilities);
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, this::attachCapabilities);

        LOGGER.info("[CosmosMod] Steel-ball physics handler registered.");
        Configuration.generateConfigs(modLoadingContext);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event){
        event.register(SpaceSuitMovementCapability.class);
    }

    private void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(
                    new ResourceLocation(MODID, "space_suit_movement"),
                    new SpaceSuitMovementProvider());
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END
                && event.player instanceof ServerPlayer serverPlayer) {
            SpaceSuitMovement.tick(serverPlayer);
        }
    }

}