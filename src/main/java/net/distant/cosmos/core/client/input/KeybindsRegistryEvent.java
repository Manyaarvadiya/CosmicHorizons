package net.distant.cosmos.core.client.input;

import net.distant.cosmos.CosmosMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class KeybindsRegistryEvent {

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event){
        event.register(CosmosKeybinds.THROTTLE);
        event.register(CosmosKeybinds.ROLL_MODE);
        event.register(CosmosKeybinds.STABILIZE);
        event.register(CosmosKeybinds.SWIM_MODE);
    }
}
