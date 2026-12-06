package net.distant.cosmos.core.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;


public class CosmosDropExperienceBlock extends DropExperienceBlock {

    // standard constructor, drops XP within the given range
    public CosmosDropExperienceBlock(MapColor color, SoundType sound,
                                     float destroyTime, float explosionResistance,
                                     UniformInt xpRange) {
        super(BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .sound(sound)
                        .strength(destroyTime, explosionResistance)
                        .requiresCorrectToolForDrops(),
                xpRange);
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
        return 15;
    }
}