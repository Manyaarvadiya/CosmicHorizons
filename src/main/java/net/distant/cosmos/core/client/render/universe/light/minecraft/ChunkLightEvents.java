package net.distant.cosmos.core.client.render.universe.light.minecraft;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChunkLightEvents {

    private ChunkLightEvents() {
    }

    // instanceof check = ignore server side levels, we only care about the client one
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event){
        if(event.getLevel() instanceof ClientLevel clientLevel) {
            ChunkAccess loadedChunk = event.getChunk();
            SunLighting.chunkLoaded(clientLevel, loadedChunk.getPos().x, loadedChunk.getPos().z);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event){
        if (event.getLevel() instanceof ClientLevel clientLevel){
            ChunkAccess unloadedChunk = event.getChunk();
            SunLighting.chunkUnloaded(clientLevel, unloadedChunk.getPos().x, unloadedChunk.getPos().z);
        }
    }
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SunLighting.reset();
    }
}
