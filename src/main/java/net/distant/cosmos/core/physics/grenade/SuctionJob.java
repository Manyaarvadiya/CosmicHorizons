package net.distant.cosmos.core.physics.grenade;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.phys.Vec3;

final class SuctionJob {

    // flags for setBlock: tell clients, skip neighbor shape updates, no drops. so blocks vanish quietly and cheaply
    static final int SILENT_REMOVAL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final double LAUNCH_MARGIN = 1.0;
    private static final double SCAN_MARGIN = 1.0;
    private static final double REWIND_STEP = 0.5;
    private static final double REWIND_MARGIN = 2.0;
    // built once for the biggest possible radius, every job reuses it around its own origin
    private static final SphereOrder SUCK_ORDER = SphereOrder.around(
            new Vec3(0.5, 0.5, 0.5), BlockPos.ZERO,
            GrenadeSettings.SUCK_RADIUS*GrenadeSettings.MERGE_MAX_GROWTH + SCAN_MARGIN);

    private final SuckedBlocks flyingBlocks = new SuckedBlocks();
    private final FinaleBlocks finaleBlocks = new FinaleBlocks();
    private final BlockPos.MutableBlockPos targetCell = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos neighborCell = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos plantChainCell = new BlockPos.MutableBlockPos();

    private Vec3 center;
    private BlockPos scanOrigin;
    private int sphereCursor;
    private double reach;
    private double reachSq;
    private double scanSq;
    private double rewoundReach;
    private int launchCounter;

    SuctionJob(Vec3 center) {
        this.center = center;
        this.scanOrigin = BlockPos.containing(center);
    }

    // called every tick while the hole grows. when the radius grows enough the cursor rewinds a bit, because the cells in the new shell were skipped before (too far at that time)
    void eat(Level currentLevel, Vec3 center, double radius, float strength, float scale, float size) {
        follow(center);

        if (radius > reach) {
            if(radius - rewoundReach >= REWIND_STEP){
                double rewindFrom = Math.max(0.0, rewoundReach - REWIND_MARGIN);
                sphereCursor = Math.min(sphereCursor, SUCK_ORDER.firstAtLeast(rewindFrom * rewindFrom));
                rewoundReach = radius;
            }

            reach = radius;
            reachSq = radius * radius;
            double scanReach = radius+SCAN_MARGIN;
            scanSq = scanReach*scanReach;
        }

        flyingBlocks.steer(center, scale);
        consume(currentLevel, budget(strength, size), scale, Mth.sqrt(size));
    }

    // no new eating, just keeps flying blocks moving and launches the finale blocks one by one
    void coast(Level level, Vec3 center, float scale){
        follow(center);
        flyingBlocks.steer(center, scale);
        finaleBlocks.tick(level, flyingBlocks);
    }

    // picks surface blocks (full block with air next to it) far enough from the center, they get thrown in later by coast()
    void finale(Level level, Vec3 center, int finaleBlockCount) {
        follow(center);
        finaleBlocks.pick(level, center, scanOrigin, finaleBlockCount);
    }
    boolean isDrained(){
        return flyingBlocks.isEmpty() && finaleBlocks.isFinished();
    }

    void release() {
        flyingBlocks.discardAll();
    }

    // hole moved to a different block: new origin and the scan starts over
    private void follow(Vec3 newCenter) {
        center = newCenter;

        BlockPos cell = BlockPos.containing(newCenter);
        if (cell.equals(scanOrigin)) return;

        scanOrigin = cell;
        sphereCursor = 0;
    }

    // how many blocks it may eat this tick, scales with strength and size, doubled while holding at full strength
    private int budget(float strength, float size) {
        int budget = Math.round(GrenadeSettings.BLOCKS_PER_TICK * Mth.clamp(strength, 0f, 1f) * Mth.sqrt(size));
        if (strength >= 1f) budget *= GrenadeSettings.HOLD_BLOCK_MULTIPLIER;
        return Math.max(1, budget);
    }

    private boolean hasPendingCells() {
        return sphereCursor < SUCK_ORDER.size() && SUCK_ORDER.distanceSq(sphereCursor) <= scanSq;
    }
    private double distanceSqTo(BlockPos position) {
        double deltaX = position.getX()+0.5 - center.x;
        double deltaY = position.getY() + 0.5 - center.y;
        double deltaZ = position.getZ() + 0.5 - center.z;
        return deltaX * deltaX + deltaY*deltaY + deltaZ * deltaZ;
    }

    // walks the sorted cells from the cursor, limited by cells scanned AND blocks eaten per tick so it doesnt lag
    // outside the launch distance every 3rd block (cap on how many fly at once) becomes a flying block, the rest just vanish
    private void consume(Level currentLevel, int budget, float scale, float load) {
        double launchDist = BlackholeRadius.horizon(scale) + LAUNCH_MARGIN;
        double orbitDistance = BlackholeRadius.orbit(scale) + LAUNCH_MARGIN;
        // CosmosMod.LOGGER.info("orbit {} -> {}", scale, orbitDistance);
        double launchDistSq = launchDist * launchDist;
        double orbitDistanceSq = orbitDistance * orbitDistance;
        int scanLimit = Math.round(GrenadeSettings.SCAN_CELLS_PER_TICK * load);
        int flyingCap = Math.round(GrenadeSettings.MAX_FLYING_BLOCKS * load);
        int cellsChecked = 0;
        // cells come sorted by distance so neighbours mostly share a chunk, only look the chunk up when it changes
        // (hasChunkAt + getBlockState did two lookups per cell)
        long lastChunkKey = Long.MIN_VALUE;
        ChunkAccess chunk = null;

        while (budget > 0 && cellsChecked < scanLimit && hasPendingCells()) {
            SUCK_ORDER.positionAt(sphereCursor, scanOrigin, targetCell);
            sphereCursor++;
            cellsChecked++;


            double distanceSq=distanceSqTo(targetCell);
            if (distanceSq > reachSq) continue;

            long packedChunkKey = ChunkPos.asLong(targetCell.getX() >> 4, targetCell.getZ() >> 4);
            if (packedChunkKey != lastChunkKey) {
                lastChunkKey = packedChunkKey;
                chunk = currentLevel.getChunk(targetCell.getX() >> 4, targetCell.getZ() >> 4, ChunkStatus.FULL, false);
            }
            if (chunk == null) continue;

            BlockState blockState = chunk.getBlockState(targetCell);
            if (!isEdible(currentLevel, blockState)) continue;

            currentLevel.setBlock(targetCell, Blocks.AIR.defaultBlockState(), SILENT_REMOVAL);
            clearDependents(currentLevel, targetCell);
            if (distanceSq > launchDistSq && blockState.getFluidState().isEmpty() && shouldLaunch(flyingCap)) {
                flyingBlocks.launch(currentLevel, targetCell, blockState, distanceSq > orbitDistanceSq);
            }

            budget--;
        }
    }

    // snow layers, plants, torches etc only stand because of the block next to them. SILENT_REMOVAL skips the shape updates that would normally pop them, so they just hung in the air. checks the 6 sides by hand, really cheap next to the setBlock
    private void clearDependents(Level level, BlockPos position) {
        for (Direction direction : Direction.values()) {
            neighborCell.setWithOffset(position, direction);
            // a side block can sit in the next chunk and getBlockState would load it
            if (direction.getAxis() != Direction.Axis.Y && !level.hasChunkAt(neighborCell)) continue;
            if (!popIfUnsupported(level, neighborCell) || direction != Direction.UP) continue;

            // tall plants / stacked stuff, keep going up while the thing above lost its support too
            plantChainCell.set(neighborCell);
            do{
                plantChainCell.move(Direction.UP);
            } while (popIfUnsupported(level, plantChainCell));
        }
    }

    private boolean popIfUnsupported(Level level, BlockPos position) {
        BlockState blockState = level.getBlockState(position);
        if (blockState.isAir() || blockState.canSurvive(level, position)) return false;

        level.setBlock(position, Blocks.AIR.defaultBlockState(), SILENT_REMOVAL);
        return true;
    }

    private boolean shouldLaunch(int flyingCap) {
        launchCounter++;
        return launchCounter % GrenadeSettings.LAUNCH_INTERVAL == 0 && !flyingBlocks.isFull(flyingCap);
    }

    // anything that isnt air and isnt unbreakable (bedrock etc)
    private boolean isEdible(Level level, BlockState blockState) {
        return !blockState.isAir() && blockState.getDestroySpeed(level, targetCell) >= 0;
    }
}