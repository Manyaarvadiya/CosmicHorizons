package net.distant.cosmos.core.network.universe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.convert.BodyIO;
import net.distant.cosmos.api.universe.convert.StarScapeIO;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.client.universe.sync.ClientUniverseReceiver;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class UniverseSyncPacket {

    // whole starscapes go over the wire as json strings, big but only sent on join / reload
    private static final Gson GSON = new GsonBuilder().create();

    private final List<StarScape> starScapes;

    public UniverseSyncPacket(List<StarScape> starScapes) {
        this.starScapes = Collections.unmodifiableList(new ArrayList<>(starScapes));
    }

    public static void encode(UniverseSyncPacket packet, FriendlyByteBuf buffer){
        buffer.writeInt(packet.starScapes.size());
        for (StarScape starScape : packet.starScapes) {
            buffer.writeUtf(GSON.toJson(StarScapeIO.write(starScape)));
            buffer.writeUtf(starScape.folderKey != null ? starScape.folderKey : "");

            List<Body> bodies = starScape.all();
            buffer.writeInt(bodies.size());
            for (Body body : bodies) {
                buffer.writeUtf(body.path);
                buffer.writeUtf(GSON.toJson(BodyIO.write(body)));
            }
        }
    }

    public static UniverseSyncPacket decode(FriendlyByteBuf buffer) {
        int count = buffer.readInt();
        List<StarScape> decoded = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            try {
                JsonObject header=GSON.fromJson(buffer.readUtf(), JsonObject.class);
                String folderKey=buffer.readUtf();
                StarScape starScape = StarScapeIO.read(header);
                starScape.folderKey = folderKey.isEmpty() ? null : folderKey;

                int bodyCount = buffer.readInt();
                for (int bodyIdx = 0; bodyIdx < bodyCount; bodyIdx++) {
                    String path = buffer.readUtf();
                    JsonObject bodyJson = GSON.fromJson(buffer.readUtf(), JsonObject.class);
                    starScape.put(BodyIO.read(path, bodyJson));
                }

                decoded.add(starScape);
            } catch (Exception decodeFailure) {
                // skips the broken starscape but the buf is out of sync after that if it died mid body
                CosmosMod.LOGGER.warn("[CosmosMod] Failed to decode starscape #" + i + ": " + decodeFailure.getMessage());
            }
        }

        return new UniverseSyncPacket(decoded);
    }

    public static void handle(UniverseSyncPacket packet,Supplier<NetworkEvent.Context> networkContext) {
        networkContext.get().enqueueWork(() -> {
            ClientUniverseReceiver.receive(packet.starScapes);
            CosmosMod.LOGGER.debug("[CosmosMod] Client received " + packet.starScapes.size() + " starscape(s).");
        });
        networkContext.get().setPacketHandled(true);
    }

    public List<StarScape> getStarScapes() { return starScapes; }
}
