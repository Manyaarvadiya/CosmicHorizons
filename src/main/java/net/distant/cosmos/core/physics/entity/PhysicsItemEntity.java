package net.distant.cosmos.core.physics.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class PhysicsItemEntity extends ItemEntity {

    protected PhysicsItemEntity(Level level, double spawnX, double spawnY, double spawnZ, ItemStack stack) {
        super(level, spawnX, spawnY, spawnZ, stack);
        setNeverPickUp();
        setPickUpDelay(Integer.MAX_VALUE);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {}
}
