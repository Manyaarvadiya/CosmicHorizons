package net.distant.cosmos;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.apache.commons.lang3.tuple.Pair;

@EventBusSubscriber(modid = CosmosMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class Configuration {
    
    static final class ServerConfig {
        final ForgeConfigSpec.DoubleValue steelShipSpeed;
        final ForgeConfigSpec.DoubleValue superSpeed;
        ServerConfig(final ForgeConfigSpec.Builder builder) {
            steelShipSpeed = builder
                    .comment("The base speed of a steel ship.")
                    .translation("config.cosmos.steelShipSpeed")
                    .defineInRange("steelShipSpeed", 2.8D, 0.0, 10000.0);
            superSpeed = builder
                    .comment("The additional speed factor when boosting, e.g., 0.48 means 48% faster than the base speed.")
                    .translation("config.cosmos.superSpeed")
                    .defineInRange("superSpeed", 0.48D, 0.0, 10000.0);
        }
    }
    public static double steelShipSpeed;
    public static double superSpeed;
    public static ServerConfig serverConfig;
    public static ForgeConfigSpec serverSpec;
    public static void generateConfigs(ModLoadingContext modLoadingContext) {
        // Create a new configuration instance
        // Register the configuration with the mod loading context
        final Pair<ServerConfig, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(ServerConfig::new);
        serverConfig = specPair.getLeft();
        serverSpec = specPair.getRight();
        modLoadingContext.registerConfig(ModConfig.Type.SERVER, serverSpec);
    }
    
	@SubscribeEvent
	public static void onConfigReloadEvent(final ModConfigEvent.Reloading event) {
        steelShipSpeed = serverConfig.steelShipSpeed.get();
        superSpeed = serverConfig.superSpeed.get();
	}
}
