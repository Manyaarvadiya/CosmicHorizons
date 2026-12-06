package net.distant.cosmos.core.block.mars;

import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class HematiteBlock extends Block {

    private final HematiteWeatherState weatherState;

    public HematiteBlock(Properties pProperties, HematiteWeatherState weatherState) {
        super(pProperties);
        this.weatherState = weatherState;
    }

    //Is this supposed to be here?? ¯\_(ツ)_/¯
    public static final TagKey<Biome> HEMATITE_OXIDIZES = TagKey.create(Registries.BIOME, new ResourceLocation("cosmos", "hematite_oxidizes"));

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (this.weatherState != HematiteWeatherState.OXIDIZED) {
            level.scheduleTick(pos, this, 35 + level.random.nextInt(30));
        }
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return this.weatherState != HematiteWeatherState.OXIDIZED;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.weatherState != HematiteWeatherState.OXIDIZED) {
            if (level.getBiome(pos).is(HEMATITE_OXIDIZES)) {
                level.scheduleTick(pos, this, 35 + random.nextInt(30));
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBiome(pos).is(HEMATITE_OXIDIZES) && canOxidize(level, pos)) {
            switch (this.weatherState) {
                case NORMAL -> {
                    level.setBlock(pos, CosmosBlocks.WEATHERED_HEMATITE.get().defaultBlockState(), 3);
                }
                case WEATHERED -> {
                    level.setBlock(pos, CosmosBlocks.OXIDIZED_HEMATITE.get().defaultBlockState(), 3);
                }
                case OXIDIZED -> {

                }
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (this.weatherState != HematiteWeatherState.OXIDIZED) {
            level.scheduleTick(pos, this, 35 + level.random.nextInt(30));
        }
    }

    private boolean canOxidize(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);

            if (neighborState.isAir()) {
                return true;
            }

            Block neighborBlock = neighborState.getBlock();
            if (neighborBlock instanceof HematiteBlock hematite) {
                if (hematite.weatherState == HematiteWeatherState.WEATHERED ||
                        hematite.weatherState == HematiteWeatherState.OXIDIZED) {
                    return true;
                }
            }
        }
        return false;
    }

    public enum HematiteWeatherState {
        NORMAL,
        WEATHERED,
        OXIDIZED
    }
}