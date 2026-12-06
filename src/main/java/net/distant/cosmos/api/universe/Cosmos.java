package net.distant.cosmos.api.universe;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.event.UniverseChange;
import net.distant.cosmos.api.universe.event.UniverseListener;
import net.distant.cosmos.api.universe.refs.BodyRefs;
import net.distant.cosmos.api.universe.render.cull.RenderSorter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class Cosmos {

    // added it here cuz why not lol
    public static final String MODID = "cosmos";
    private Cosmos() {}

    private record Snapshot(Map<String, StarScape> scapes, Map<StarScape, RenderSorter> sorters,
                            Map<String, StarScape> scapeByDimension, Map<String, Body> bodyByDimension) {}

    private static final Object LOCK = new Object();
    private static final List<UniverseListener> listeners = new CopyOnWriteArrayList<>();
    private static final AtomicInteger revision = new AtomicInteger();
    private static volatile Snapshot universeSnapshot = indexed(Map.of(), Map.of());
    private static volatile StarScape currentScape;
    private static volatile long tickCounter = 0;

    private static Snapshot indexed(Map<String, StarScape> scapes, Map<StarScape, RenderSorter> sorters) {
        Map<String, StarScape> scapeByDim = new LinkedHashMap<>();
        Map<String, Body> bodyIndex = new LinkedHashMap<>();
        for (StarScape starScape : scapes.values()) {
            if (starScape.dimensionId != null) scapeByDim.put(starScape.dimensionId, starScape);
            for (Body dimBody : starScape.all()) {
                if (dimBody.dimensionId != null) {
                    scapeByDim.put(dimBody.dimensionId, starScape);
                    bodyIndex.put(dimBody.dimensionId, dimBody);
                }
            }
        }
        return new Snapshot(Collections.unmodifiableMap(scapes), Collections.unmodifiableMap(sorters),
                Collections.unmodifiableMap(scapeByDim), Collections.unmodifiableMap(bodyIndex));
    }

    private static void publish(Map<String, StarScape> scapes, Map<StarScape, RenderSorter> sorters){
        universeSnapshot = indexed(scapes, sorters);
        revision.incrementAndGet();
    }

    private static void fire(UniverseChange change) {
        for (UniverseListener listener : listeners) {
            try {
                change.deliver(listener);
            } catch (Exception listenerFailure) {
                CosmosMod.LOGGER.error("[CosmosMod] universe listener failed", listenerFailure);
            }
        }
    }

    public static void addListener(UniverseListener listener) {
        listeners.add(listener);
    }

    public static void removeListener(UniverseListener listener) {
        listeners.remove(listener);
    }

    public static int revision() {
        return revision.get();
    }

    public static void markDimensionIndexDirty(){
        synchronized (LOCK){
            Snapshot now = universeSnapshot;
            publish(new LinkedHashMap<>(now.scapes()), new LinkedHashMap<>(now.sorters()));
        }
    }

    // revision in the high bits, tick in the low
    public static long stamp(){
        return ((long) revision() << 32) ^ (tickCounter & 0xFFFFFFFFL);
    }

    public static void onServerTick(){
        tickCounter++;
    }

    public static StarScape createStarScape(String name){
        StarScape starScape = new StarScape(name);
        register(starScape);
        return starScape;
    }
    public static StarScape createStarScape(String name, String folderKey) {
        StarScape starScape =new StarScape(name);
        starScape.folderKey = folderKey;
        register(starScape);
        return starScape;
    }
    public static void register(StarScape starScape) {
        replace(starScape);
    }

    public static void replace(StarScape starScape) {
        String scapeKey = starScape.key();
        StarScape before;
        synchronized (LOCK){
            Snapshot now = universeSnapshot;
            before = now.scapes().get(scapeKey);

            Map<String, StarScape> scapes = new LinkedHashMap<>(now.scapes());
            Map<StarScape, RenderSorter> sorters = new LinkedHashMap<>(now.sorters());
            scapes.put(scapeKey, starScape);

            if (before != null && before != starScape) sorters.remove(before);
            sorters.putIfAbsent(starScape, new RenderSorter());
            if (before != null && before == currentScape) currentScape = starScape;

            publish(scapes, sorters);

        }
        fire(before == null ? new UniverseChange.ScapeAdded(scapeKey, starScape) : new UniverseChange.ScapeReplaced(scapeKey, before, starScape));
    }

    public static void replaceAll(Collection<StarScape> incoming) {
        Map<String, StarScape> before;
        Map<String, StarScape> after = new LinkedHashMap<>();
        synchronized (LOCK){
            Snapshot now = universeSnapshot;
            before = now.scapes();
            Map<StarScape, RenderSorter> sorters = new LinkedHashMap<>();

            for(StarScape starScape : incoming){
                after.put(starScape.key(), starScape);
                RenderSorter kept = now.sorters().get(starScape);
                sorters.put(starScape, kept != null ? kept : new RenderSorter());
            }

            if (currentScape != null && !after.containsValue(currentScape)) currentScape = null;
            publish(after, sorters);
        }
        fire(new UniverseChange.ReplacedAll(before, Collections.unmodifiableMap(after)));
    }

    public static void removeStarScape(String scapeKey) {
        StarScape removed;
        synchronized (LOCK) {
            Snapshot now = universeSnapshot;
            removed = now.scapes().get(scapeKey);

            if (removed == null) return;

            Map<String, StarScape> scapes = new LinkedHashMap<>(now.scapes());
            Map<StarScape, RenderSorter> sorters = new LinkedHashMap<>(now.sorters());

            scapes.remove(scapeKey);
            sorters.remove(removed);
            if(removed == currentScape) currentScape = null;

            publish(scapes, sorters);
        }
        fire(new UniverseChange.ScapeRemoved(scapeKey, removed));
    }

    public static StarScape getStarScape(String scapeKey) {
        return universeSnapshot.scapes().get(scapeKey);
    }

    public static Collection<StarScape> getAllStarScapes(){
        return universeSnapshot.scapes().values();
    }

    public static RenderSorter getRenderSorter(StarScape starScape) {
        RenderSorter found = universeSnapshot.sorters().get(starScape);
        if (found != null) return found;
        synchronized (LOCK) {
            Snapshot now = universeSnapshot;
            found = now.sorters().get(starScape);
            if(found != null) return found;
            found = new RenderSorter();
            Map<StarScape, RenderSorter> sorters = new LinkedHashMap<>(now.sorters());
            sorters.put(starScape, found);
            universeSnapshot = new Snapshot(now.scapes(), Collections.unmodifiableMap(sorters), now.scapeByDimension(), now.bodyByDimension());
            return found;
        }
    }

    public static void setCurrent(StarScape starScape) { currentScape = starScape; }
    public static void setCurrent(String scapeKey){ currentScape = getStarScape(scapeKey); }
    public static StarScape getCurrent(){ return currentScape; }

    public static void clear(){
        replaceAll(List.of());
    }

    public static Star addStar(StarScape starScape,String path, String parent) {
        Star star = new Star();
        star.path = path;
        star.parent = parent;
        put(starScape, star);
        return star;
    }
    public static Planet addPlanet(StarScape starScape, String path, String parent) {
        Planet planet = new Planet();
        planet.path = path;
        planet.parent = parent;
        put(starScape, planet);
        return planet;
    }
    public static BlackHole addBlackHole(StarScape starScape, String path, String parent) {
        BlackHole blackHole = new BlackHole();
        blackHole.path = path;
        blackHole.parent = parent;
        put(starScape, blackHole);
        return blackHole;
    }

    public static void put(StarScape starScape, Body body) {
        Body before = starScape.get(body.path);
        starScape.put(body);
        getRenderSorter(starScape).invalidate();
        markDimensionIndexDirty();
        fire(before == null ? new UniverseChange.BodyAdded(starScape, body) : new UniverseChange.BodyChanged(starScape, before, body));
    }

    public static boolean reparent(StarScape starScape, Body body, String newParent) {
        String previousParentPath = body.parent;
        if(!BodyRefs.reparent(starScape, body, newParent)) return false;
        getRenderSorter(starScape).invalidate();
        fire(new UniverseChange.BodyReparented(starScape, body, previousParentPath));
        return true;
    }


    public static boolean rename(StarScape starScape, Body body, String newPath) {
        String previousPath = body.path;
        if(!BodyRefs.rename(starScape, body, newPath)) return false;
        getRenderSorter(starScape).invalidate();
        markDimensionIndexDirty();
        fire(new UniverseChange.BodyRenamed(starScape, body, previousPath));
        return true;
    }

    public static List<Body> remove(StarScape starScape, Body body){
        return remove(starScape, body, BodyRefs.Policy.CHILDREN);
    }

    public static List<Body> remove(StarScape starScape, Body body, BodyRefs.Policy policy){
        List<Body> removed = BodyRefs.remove(starScape, body, policy).removed();
        if(removed.isEmpty()) return removed;
        getRenderSorter(starScape).invalidate();
        markDimensionIndexDirty();
        fire(new UniverseChange.BodyRemoved(starScape, new ArrayList<>(removed)));
        return removed;
    }

    public static Optional<Body> find(StarScape starScape, String name) {
        return starScape.findByName(name);
    }

    public static StarScape findStarScapeByDimension(String dimensionId) {
        if(dimensionId == null) return null;
        return universeSnapshot.scapeByDimension().get(dimensionId);
    }

    public static Body findBodyByDimension(String dimensionId){
        if(dimensionId == null) return null;
        return universeSnapshot.bodyByDimension().get(dimensionId);
    }

    public static float getGravity(String dimensionId) {
        if (dimensionId == null) return Defaults.DIMENSION_GRAVITY;
        Snapshot now = universeSnapshot;
        StarScape starScape = now.scapeByDimension().get(dimensionId);
        if(starScape == null) return Defaults.DIMENSION_GRAVITY;
        if (dimensionId.equals(starScape.dimensionId)) return starScape.dimensionGravity;
        Body dimensionBody = now.bodyByDimension().get(dimensionId);
        return dimensionBody != null ? dimensionBody.dimensionGravity : Defaults.DIMENSION_GRAVITY;
    }
}
