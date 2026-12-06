package net.distant.cosmos.core.item.steelball;

import net.distant.cosmos.core.client.render.item.steelball.SteelBallItemRenderer;
import net.distant.cosmos.core.physics.entity.SteelBallEntity;
import net.distant.cosmos.core.item.ThrowableItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public class SteelBallItem extends ThrowableItem {

    private final SteelBallType type;

    public SteelBallItem(SteelBallType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public SteelBallType getBallType() {
        return type;
    }

    @Override
    protected ItemEntity createEntity(Level level, Vec3 position, ItemStack stack) {
        return new SteelBallEntity(level, position.x, position.y, position.z, stack);
    }

    @Override
    protected Supplier<? extends BlockEntityWithoutLevelRenderer> rendererFactory() {
        return SteelBallItemRenderer::new;
    }
}
