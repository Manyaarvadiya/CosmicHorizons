package net.distant.cosmos.core.universe.sync;

import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.loader.UniverseLoader;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.network.universe.UniverseSyncPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CosmosUniverseDataLoader {

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new Listener());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // channel not registered yet, nothing to send
        if (CosmosNetworkHandler.INSTANCE == null) return;
        syncTo(player);
    }

    private static void syncAll() {
        // server is only used for the null check
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if(server == null || CosmosNetworkHandler.INSTANCE == null) return;
        List<StarScape> starscapes = new ArrayList<>(net.distant.cosmos.api.universe.Cosmos.getAllStarScapes());
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.ALL.noArg(),new UniverseSyncPacket(starscapes));
    }

    private static void syncTo(ServerPlayer player) {
        List<StarScape> starscapes = new ArrayList<>(net.distant.cosmos.api.universe.Cosmos.getAllStarScapes());
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new UniverseSyncPacket(starscapes));
    }
    private static class Listener extends SimplePreparableReloadListener<UniverseLoader.LoadResult> {

        @Override
        protected UniverseLoader.LoadResult prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
            return UniverseLoader.prepare(resourceManager, profiler);
        }
        @Override
        protected void apply(UniverseLoader.LoadResult loadResult, ResourceManager resourceManager, ProfilerFiller profiler) {
            // after a reload everybody gets the whole universe again
            UniverseLoader.apply(loadResult);
            syncAll();
        }
    }
}