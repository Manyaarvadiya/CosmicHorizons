package net.distant.cosmos.core.block.base;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;

public class CosmosBaseBlock extends Block {

    public CosmosBaseBlock(MapColor color, SoundType sound, float destroyTime, float explosionResistance) {
        super(BlockBehaviour.Properties.of()
                .mapColor(color)
                .sound(sound)
                .strength(destroyTime, explosionResistance));
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
        return 15;
    }
}