package net.distant.cosmos.core.physics.grenade;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class FinaleBlocks {

    private static final double MIN_DISTANCE_SQ = GrenadeSettings.FINALE_MIN_DISTANCE*GrenadeSettings.FINALE_MIN_DISTANCE;

    private final List<BlockPos> candidates = new ArrayList<>();
    private final BlockPos.MutableBlockPos neighborCell = new BlockPos.MutableBlockPos();

    private int blocksLeft;
    private int waitTicks;

    // picks surface blocks (full block with air next to it) far enough from the center, they get thrown in later by tick()
    void pick(Level level, Vec3 center, BlockPos scanOrigin, int finaleBlockCount) {
        blocksLeft = finaleBlockCount;
        waitTicks = 0;
        candidates.clear();

        SphereOrder finaleArea = SphereOrder.around(center, scanOrigin, GrenadeSettings.FINALE_PICK_RADIUS);
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

        for(int i = 0; i < finaleArea.size(); i++) {
            if (finaleArea.distanceSq(i) < MIN_DISTANCE_SQ) continue;

            finaleArea.positionAt(i, scanOrigin, cell);
            if (isFinaleBlock(level, cell)) candidates.add(cell.immutable());
        }
    }

    // one block every FINALE_GAP_TICKS until the count runs out, called from the coast phase
    void tick(Level level, SuckedBlocks flyingBlocks) {
        if (blocksLeft <= 0) return;
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        launchOne(level, flyingBlocks);
        waitTicks = GrenadeSettings.FINALE_GAP_TICKS;
    }

    boolean isFinished() {
        return blocksLeft <= 0;
    }

    private void launchOne(Level level, SuckedBlocks flyingBlocks) {
        while (!candidates.isEmpty()) {
            BlockPos position = candidates.remove(level.getRandom().nextInt(candidates.size()));
            if (!isFinaleBlock(level, position)) continue;

            BlockState blockState = level.getBlockState(position);
            level.setBlock(position, Blocks.AIR.defaultBlockState(), SuctionJob.SILENT_REMOVAL);
            flyingBlocks.launchFinale(level, position, blockState, GrenadeSettings.FINALE_HEAD_START);
            blocksLeft--;
            return;
        }

        blocksLeft = 0;
    }

    // solid full block, no block entity, no fluid, breakable, and at least one side touching air
    private boolean isFinaleBlock(Level level, BlockPos position) {
        if (!level.hasChunkAt(position)) return false;

        BlockState blockState = level.getBlockState(position);
        if (blockState.isAir() || blockState.hasBlockEntity() || !blockState.getFluidState().isEmpty()) return false;
        if (blockState.getDestroySpeed(level, position) < 0 || !blockState.isCollisionShapeFullBlock(level, position)) return false;

        for (Direction direction : Direction.values()) {
            neighborCell.setWithOffset(position, direction);
            if (level.isEmptyBlock(neighborCell)) return true;
        }

        return false;
    }
}