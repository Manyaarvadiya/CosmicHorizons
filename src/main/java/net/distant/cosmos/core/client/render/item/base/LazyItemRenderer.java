package net.distant.cosmos.core.client.render.item.base;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Supplier;
public final class LazyItemRenderer implements IClientItemExtensions {

    private final Supplier<? extends BlockEntityWithoutLevelRenderer> factory;
    private BlockEntityWithoutLevelRenderer renderer; // made on first use, the models arent ready when the items register

    public LazyItemRenderer(Supplier<? extends BlockEntityWithoutLevelRenderer> factory) {
        this.factory = factory;
    }

    @Override
    // only the render thread shuold call this, so no locking
    public BlockEntityWithoutLevelRenderer getCustomRenderer(){
        if(renderer == null) renderer = factory.get();
        return renderer;
    }
}
