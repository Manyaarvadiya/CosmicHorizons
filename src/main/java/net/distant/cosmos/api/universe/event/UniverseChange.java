package net.distant.cosmos.api.universe.event;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;

import java.util.List;
import java.util.Map;

public sealed interface UniverseChange {

    void deliver(UniverseListener listener);

    record ReplacedAll(Map<String, StarScape> before, Map<String, StarScape> after) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.replacedAll(this);
        }
    }

    record ScapeAdded(String scapeKey, StarScape scape) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.scapeAdded(this);
        }
    }

    record ScapeRemoved(String scapeKey, StarScape scape) implements UniverseChange {
        public void deliver(UniverseListener listener){
            listener.changed(this);
            listener.scapeRemoved(this);
        }
    }

    record ScapeReplaced(String scapeKey, StarScape before, StarScape after) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.scapeReplaced(this);
        }
    }

    record BodyAdded(StarScape scape, Body body) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.bodyAdded(this);
        }
    }

    record BodyRemoved(StarScape scape, List<Body> removed) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.bodyRemoved(this);
        }
    }

    record BodyChanged(StarScape scape, Body before, Body after) implements UniverseChange {
        public void deliver(UniverseListener listener){
            listener.changed(this);
            listener.bodyChanged(this);
        }
    }

    record BodyRenamed(StarScape scape, Body body, String oldPath) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.bodyRenamed(this);
        }
    }

    record BodyReparented(StarScape scape, Body body, String oldParent) implements UniverseChange {
        public void deliver(UniverseListener listener) {
            listener.changed(this);
            listener.bodyReparented(this);
        }
    }
}
