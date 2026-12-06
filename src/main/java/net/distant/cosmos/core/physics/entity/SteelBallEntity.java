package net.distant.cosmos.core.physics.entity;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

// no behaviour of its own, all the physics lives in PhysicsItemEntity
public class SteelBallEntity extends PhysicsItemEntity {

    public SteelBallEntity(Level level,double spawnX, double spawnY, double spawnZ, ItemStack stack) {
        super(level,spawnX, spawnY, spawnZ, stack);
    }
}
