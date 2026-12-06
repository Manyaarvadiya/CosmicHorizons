package net.distant.cosmos.core.physics;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.world.entity.item.ItemEntity;

public final class BallGravity {

    private static final double MIN_IMPACT_SPEED = 0.01;

    private BallGravity(){}

    // cosmos dimensions have thier own gravity, everywhere else its just 1
    public static double scaleFor(ItemEntity entity) {
        return CosmosGravity.isCosmosDimension(entity) ? CosmosGravity.getMultiplier(entity) : 1.0;
    }

    // lower gravity means lower speeds, so the bounce threshold has to scale down too or the ball would never bounce on a low gravity planet. floor of 0.01 so it still stops
    public static double minImpactSpeed(double gravityScale) {
        return Math.max(MIN_IMPACT_SPEED,BallConstants.MIN_BOUNCE_SPEED * gravityScale);
    }
}
