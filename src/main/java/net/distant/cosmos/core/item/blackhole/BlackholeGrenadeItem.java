package net.distant.cosmos.core.item.blackhole;

import net.distant.cosmos.core.client.render.item.blackhole.BlackholeGrenadeItemRenderer;
import net.distant.cosmos.core.physics.entity.BlackholeGrenadeEntity;
import net.distant.cosmos.core.item.ThrowableItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public class BlackholeGrenadeItem extends ThrowableItem {

    public BlackholeGrenadeItem(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemEntity createEntity(Level level, Vec3 position, ItemStack stack) {
        return new BlackholeGrenadeEntity(level, position.x, position.y, position.z, stack);
    }


    @Override
    protected Supplier<? extends BlockEntityWithoutLevelRenderer> rendererFactory() {
        return BlackholeGrenadeItemRenderer::new;
    }
}
