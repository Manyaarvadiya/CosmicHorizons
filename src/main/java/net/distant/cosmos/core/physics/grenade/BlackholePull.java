package net.distant.cosmos.core.physics.grenade;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class BlackholePull {

    // the black hole center is a bit above the entity posistion (the model center)
    private static final double CENTER_HEIGHT = 0.1875;

    private final BlockEater blockEater = new BlockEater();

    // grows phase: blocks + entities get pulled in. strength 0..1 is how far along the growth is
    // server only, the client doesnt touch blocks
    void pull(ItemEntity grenade, float strength, float scale, float size) {
        if(strength <= 0f) return;

        Level grenadeLevel = grenade.level();
        if (grenadeLevel.isClientSide()) return;
        Vec3 center = centerOf(grenade);
        double radius = radiusOf(strength, size);

        blockEater.eat(grenadeLevel, grenade.getId(), center, radius, strength, scale, size);
        EntityPuller.pull(grenadeLevel, grenade, center, radius, strength);
    }

    // shrinking phase: the block eating coasts (no new blocks) but entities still get pulled while strength is up
    void ebb(ItemEntity grenade, float strength, float scale, float size) {
        Level grenadeLevel = grenade.level();
        if(grenadeLevel.isClientSide()) return;

        Vec3 center = centerOf(grenade);
        blockEater.coast(grenadeLevel,grenade.getId(), center, scale);
        if(strength <= 0f) return;

        EntityPuller.pull(grenadeLevel, grenade, center, radiusOf(strength, size), strength);
    }

    // throws a few surface blocks in at the end
    void finale(ItemEntity grenade) {
        Level grenadeLevel = grenade.level();
        if (grenadeLevel.isClientSide()) return;

        blockEater.finale(grenadeLevel, grenade.getId(), centerOf(grenade), GrenadeSettings.FINALE_BLOCK_COUNT);
    }

    // after the shrink: just keep the already flying blocks moving until they are all in
    void drain(ItemEntity grenade, float scale) {
        Level grenadeLevel = grenade.level();
        if (grenadeLevel.isClientSide()) return;

        blockEater.coast(grenadeLevel, grenade.getId(), centerOf(grenade), scale);
    }

    boolean isDrained(ItemEntity grenade) {
        return blockEater.isDrained(grenade.getId());
    }

    void forget(int grenadeId) {
        blockEater.forget(grenadeId);
    }

    // suck radius scales with strength and hole size, never under the horizon + 1
    private double radiusOf(float strength, float size) {
        double maxRadius = GrenadeSettings.SUCK_RADIUS * size;
        return Mth.clamp(maxRadius * strength, GrenadeSettings.EVENT_HORIZON_RADIUS + 1.0, maxRadius);
    }

    private Vec3 centerOf(ItemEntity grenade){
        return grenade.position().add(0, CENTER_HEIGHT, 0);
    }
}