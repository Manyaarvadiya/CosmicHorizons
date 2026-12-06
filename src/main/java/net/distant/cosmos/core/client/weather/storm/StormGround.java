package net.distant.cosmos.core.client.weather.storm;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
// reads the ground under a storm for the particle height and color
public final class StormGround {

    private static final int UP = 6;
    private static final int DOWN = 10; // blocks below the guess to look down to
    private static final int DEPTH = 12;

    private StormGround() {}

    // ground height at the spot with leaves skipped - gives back the guess if nothing is found
    // walks down from a bit above the guess, skipping leaves so the funnel sits on real ground and not the canopy
    // solid collision or any fluid counts as ground
    static double top(ClientLevel clientLevel, double sampleX, double sampleZ, double around) {
        int blockX = Mth.floor(sampleX);
        int blockZ = Mth.floor(sampleZ);
        if (!clientLevel.hasChunk(blockX >> 4, blockZ >> 4)) return around;

        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        int topY = Mth.floor(around) + UP;
        int lowestY = Math.max(clientLevel.getMinBuildHeight(), Mth.floor(around) - DOWN);

        for (int yValue = topY; yValue >= lowestY; yValue--) {
            position.set(blockX, yValue, blockZ);
            BlockState blockState = clientLevel.getBlockState(position);
            if (blockState.is(BlockTags.LEAVES)) continue;
            if(!blockState.getCollisionShape(clientLevel, position).isEmpty() || !blockState.getFluidState().isEmpty()) return yValue+1.0;
        }
        return around;
    }


    // map color of the surface at the spot - 0 if there is none
    // todo : find a better way to get the color
    // MapColor.col is the same rgb the map item uses, easy way to get one color per block
    public static int tone(ClientLevel clientLevel, double sampleX, double sampleY, double sampleZ) {
        int blockX = Mth.floor(sampleX);
        int blockZ = Mth.floor(sampleZ);
        if(!clientLevel.hasChunk(blockX >> 4, blockZ >> 4)) return 0;

        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        int scanEndY = Math.max(clientLevel.getMinBuildHeight(), Mth.floor(sampleY) - DEPTH);

        for (int by = Mth.floor(sampleY); by >= scanEndY; by--) {
            position.set(blockX, by, blockZ);
            BlockState blockState = clientLevel.getBlockState(position);
            if (blockState.is(BlockTags.LEAVES)) continue;
            if (!blockState.getCollisionShape(clientLevel, position).isEmpty() || !blockState.getFluidState().isEmpty()) return blockState.getMapColor(clientLevel, position).col;
        }
        return 0;
    }
}
