package net.distant.cosmos.core.network;

import net.distant.cosmos.core.network.physics.BallRotationPacket;
import net.distant.cosmos.core.network.physics.BlackholeStatePacket;
import net.distant.cosmos.core.network.ship.ShipHandoffPacket;
import net.distant.cosmos.core.network.ship.ShipLandingPacket;
import net.distant.cosmos.core.network.ship.SpaceshipInputPacket;
import net.distant.cosmos.core.network.suit.PlayerImpulsePacket;
import net.distant.cosmos.core.network.suit.SpaceSuitInputPacket;
import net.distant.cosmos.core.network.suit.SpaceSuitRestorePacket;
import net.distant.cosmos.core.network.suit.SpaceSuitSyncPacket;
import net.distant.cosmos.core.network.universe.TeleportRequestPacket;
import net.distant.cosmos.core.network.universe.UniverseSyncPacket;
import net.distant.cosmos.core.network.weather.meteor.MeteorDespawnPacket;
import net.distant.cosmos.core.network.weather.meteor.MeteorPositionPacket;
import net.distant.cosmos.core.network.weather.meteor.MeteorSpawnPacket;
import net.distant.cosmos.core.network.weather.storm.StormRipPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public class CosmosNetworkHandler {
    // bump this whenever a packet changes, both sides have to match or you cant join
    private static final String PROTOCOL_VERSION = "12";
    public static SimpleChannel INSTANCE;

    public static void register() {
        if(INSTANCE != null) return;
        INSTANCE = NetworkRegistry.newSimpleChannel(
                new ResourceLocation("cosmos", "network"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );

        // ids come from the order below, dont reorder stuff in the middle. add new ones at the end
        int nextPacketId = 0;
        INSTANCE.registerMessage(nextPacketId++, UniverseSyncPacket.class,
                UniverseSyncPacket::encode, UniverseSyncPacket::decode, UniverseSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, TeleportRequestPacket.class,
                TeleportRequestPacket::encode, TeleportRequestPacket::decode, TeleportRequestPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, SpaceshipInputPacket.class,
                SpaceshipInputPacket::encode, SpaceshipInputPacket::decode, SpaceshipInputPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, MeteorSpawnPacket.class,
                MeteorSpawnPacket::encode, MeteorSpawnPacket::decode, MeteorSpawnPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, MeteorDespawnPacket.class,
                MeteorDespawnPacket::encode, MeteorDespawnPacket::decode, MeteorDespawnPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, MeteorPositionPacket.class,
                MeteorPositionPacket::encode, MeteorPositionPacket::decode, MeteorPositionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, SpaceSuitInputPacket.class,
                SpaceSuitInputPacket::encode, SpaceSuitInputPacket::decode, SpaceSuitInputPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, StormRipPacket.class,
                StormRipPacket::encode, StormRipPacket::decode, StormRipPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, BallRotationPacket.class,
                BallRotationPacket::encode, BallRotationPacket::decode, BallRotationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, SpaceSuitSyncPacket.class,
                SpaceSuitSyncPacket::encode, SpaceSuitSyncPacket::decode, SpaceSuitSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,SpaceSuitRestorePacket.class,
                SpaceSuitRestorePacket::encode, SpaceSuitRestorePacket::decode, SpaceSuitRestorePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ShipLandingPacket.class,
                ShipLandingPacket::encode, ShipLandingPacket::decode, ShipLandingPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, ShipHandoffPacket.class,
                ShipHandoffPacket::encode, ShipHandoffPacket::decode, ShipHandoffPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, PlayerImpulsePacket.class,
                PlayerImpulsePacket::encode, PlayerImpulsePacket::decode, PlayerImpulsePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, BlackholeStatePacket.class,
                BlackholeStatePacket::encode, BlackholeStatePacket::decode, BlackholeStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
