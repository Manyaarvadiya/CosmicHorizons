package net.distant.cosmos.api.universe.event;

import net.distant.cosmos.api.universe.event.UniverseChange.*;

public interface UniverseListener {

    default void changed(UniverseChange change){}

    default void replacedAll(ReplacedAll change){}

    default void scapeAdded(ScapeAdded change){}

    default void scapeRemoved(ScapeRemoved change){}

    default void scapeReplaced(ScapeReplaced change) {}

    default void bodyAdded(BodyAdded change) {}

    default void bodyRemoved(BodyRemoved change) {}

    default void bodyChanged(BodyChanged change) {}

    default void bodyRenamed(BodyRenamed change){}

    default void bodyReparented(BodyReparented change) {}
}
