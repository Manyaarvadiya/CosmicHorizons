package net.distant.cosmos.core.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

public class CosmosGravityBlock extends FallingBlock {

    public CosmosGravityBlock(MapColor color, SoundType sound, float destroyTime, float explosionResistance) {
        super(Properties.of()
                .mapColor(color)
                .sound(sound)
                .strength(destroyTime, explosionResistance));
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
        return 15;
    }

}