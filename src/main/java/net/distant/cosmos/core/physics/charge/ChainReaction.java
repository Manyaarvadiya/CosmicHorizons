package net.distant.cosmos.core.physics.charge;

import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

final class ChainReaction {

    private static final double RADIUS = 6.0;

    private final ChargeFuse chargeFuse;

    ChainReaction(ChargeFuse fuse) {
        this.chargeFuse = fuse;
    }

    // called after one charge blew up. every other armed charge within 6 blocks gets its fuse cut short so they go off in a chain
    // the box is just a cheap first filter, the real check is the distance below
    void trigger(Level chargeBlastLevel, ItemEntity source, double blastX, double blastY, double blastZ) {
        AABB area = new AABB(blastX - RADIUS, blastY - RADIUS, blastZ - RADIUS, blastX + RADIUS, blastY+RADIUS, blastZ + RADIUS);

        for(Entity nearbyBlastCharge : chargeBlastLevel.getEntities(source, area, otherEntity -> isOtherCharge(otherEntity, source))) {
            if (!chargeFuse.isArmed(nearbyBlastCharge.getId())) continue;
            if (nearbyBlastCharge.distanceToSqr(blastX, blastY, blastZ) > RADIUS*RADIUS) continue;

            chargeFuse.shorten(nearbyBlastCharge.getId());
        }
    }

    private boolean isOtherCharge(Entity entity,ItemEntity source) {
        return entity instanceof ItemEntity item
                && item.getId() != source.getId()
                && item.getItem().getItem() instanceof BlastChargeItem;
    }
}
