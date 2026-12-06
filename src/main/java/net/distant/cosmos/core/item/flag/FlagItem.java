package net.distant.cosmos.core.item.flag;

import net.distant.cosmos.core.client.render.item.base.LazyItemRenderer;
import net.distant.cosmos.core.client.render.item.flag.FlagItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

// a ctrl + middle clicked flag carries the whole block entity (every pole of the block). placing that would overwrite the poles
// that are already in the block and bring the old cells back, so the block entity tag is ignored and FlagBlock reads the one banner tag instead
public class FlagItem extends BlockItem {
    public FlagItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos position, Level level, @Nullable Player player, ItemStack stack, BlockState blockState) {
        return false;
    }

    // the item model is builtin/entity, FlagItemRenderer draws the pole and whatever banner the stack carries
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new LazyItemRenderer(FlagItemRenderer::new));
    }
}
