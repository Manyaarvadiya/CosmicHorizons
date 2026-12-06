package net.distant.cosmos.core.physics.entity;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class BlastChargeEntity extends PhysicsItemEntity {

    public BlastChargeEntity(Level level, double spawnX, double spawnY, double spawnZ, ItemStack stack) {
        super(level, spawnX, spawnY, spawnZ, stack);
    }


    @Override
    public boolean ignoreExplosion() {
        return true;
    }
}
