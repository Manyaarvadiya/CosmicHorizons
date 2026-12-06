package net.distant.cosmos.core.event.suit;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.suit.SpaceSuitBody;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.network.suit.SpaceSuitRestorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpaceSuitBodyEvents {
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        // end phase so everything else already ran
        if(event.phase != TickEvent.Phase.END) return;

        Player player = event.player;
        if (!(player instanceof SpaceSuitBody suitBody)) return;

        boolean shouldBeSmol = SpaceSuitMovement.isActive(player);
        if (shouldBeSmol) {
            SpaceSuitMovement.collectNearby(player);

            if(player instanceof ServerPlayer serverPlayer) SpaceSuitMovement.tick(serverPlayer);
        }

        if (suitBody.cosmos$isCompact() == shouldBeSmol) return;

        // refreshDimensions right after flipping compact, the box stays the old size until something else triggers it
        suitBody.cosmos$setCompact(shouldBeSmol);
        player.refreshDimensions();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        // resend the saved body rot on login or the suit snaps upright
        if(!(event.getEntity() instanceof ServerPlayer player) || !SpaceSuitMovement.isActive(player)) return;

        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> CosmosNetworkHandler.INSTANCE.send(
                PacketDistributor.PLAYER.with(() -> player),
                new SpaceSuitRestorePacket(suitMovement.getBodyRot(),suitMovement.isSwimming(), suitMovement.getProneAngle(), suitMovement.getCrawlOffset())));
    }
}
