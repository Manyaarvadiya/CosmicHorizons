package net.distant.cosmos.core.physics.charge;

import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class StuckCharges {

    // where and on which face a charge got stuck, by entity id
    record Anchor(SurfaceFace face, double worldX, double worldY, double worldZ) {}


    private final Map<Integer,Anchor> anchors = new ConcurrentHashMap<>();

    boolean isStuck(int blastChargeEntityId) {
        return anchors.containsKey(blastChargeEntityId);
    }

    Anchor anchorOf(int blastChargeEntityId) {
        return anchors.get(blastChargeEntityId);
    }

    void attach(int blastChargeEntityId,SurfaceFace face, Vec3 position) {
        anchors.put(blastChargeEntityId, new Anchor(face, position.x, position.y, position.z));
    }

    void release(int blastChargeEntityId) {
        anchors.remove(blastChargeEntityId);
    }
}