package net.distant.cosmos.core.client.universe.sync;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.client.render.universe.MainRenderer;
import java.util.List;

public class ClientUniverseReceiver {
    public static void receive(List<StarScape> incoming) {
        Cosmos.replaceAll(incoming);
        MainRenderer.resetDimensionTracking();
    }
}
