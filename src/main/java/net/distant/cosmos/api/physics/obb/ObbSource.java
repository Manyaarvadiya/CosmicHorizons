package net.distant.cosmos.api.physics.obb;

import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.joml.Quaternionf;

import java.util.List;

public interface ObbSource {

    List<OrientedBox> obbBoxes();


    default boolean solidToEntities() {
        return true;
    }

    default boolean solidToObbs() {
        return true;
    }

    default Quaternionf obbSpin() {
        return new Quaternionf();
    }

    default Level obbLevel() {
        return this instanceof Entity e ? e.level() : null;
    }

    default Entity obbOwner() {
        return this instanceof Entity e ? e : null;
    }
}
