package net.distant.cosmos.api.universe.light.engine;

import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.LightWorld;
import net.distant.cosmos.api.universe.light.SectionOpacity;
import net.distant.cosmos.api.universe.light.engine.storage.ChunkKey;
import net.distant.cosmos.api.universe.light.engine.storage.ColumnGrid;
import net.distant.cosmos.api.universe.light.engine.storage.LightColumn;
import net.distant.cosmos.api.universe.light.engine.storage.LightCursor;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.distant.cosmos.api.universe.light.engine.storage.NibbleLayer;
import net.distant.cosmos.api.universe.light.engine.storage.SectionKey;
import it.unimi.dsi.fastutil.longs.LongIterator;

// sunlight per block for one fixed light direction. goes section by section along the main axis of the ray,
// result is stored as nibble layers per chunk column
public final class DirectionalLightEngine implements LightField {

    // recursion cap for resolveUpstream -> compute. dont crank this up, its real recursion
    // and a stack overflow here is a bitch to debug
    private static final int MAX_DEPTH = 400;

    private final RayGeometry rayGeometry;
    private final MarchAxis marchAxis;
    private final LightWorld lightWorld;
    private final ColumnGrid columnGrid = new ColumnGrid();

    // orderedQueue = whole chunks by distance, urgentQueue = single sections from block edits
    private final LongQueue orderedQueue = new LongQueue();
    private final LongQueue urgentQueue = new LongQueue();
    private final DirtySections dirtySections= new DirtySections();
    private final SectionPropagator sectionPropagator = new SectionPropagator();
    private final NeighborLayers neighborLayers = new NeighborLayers();

    public DirectionalLightEngine(RayGeometry rayGeometry, LightWorld lightWorld) {
        this.rayGeometry = rayGeometry;
        this.marchAxis = rayGeometry.marchAxis();
        this.lightWorld = lightWorld;
    }
    public RayGeometry geometry() {
        return rayGeometry;
    }

    @Override
    public float directionX() {
        return rayGeometry.rayDirectionX();
    }

    @Override
    public float directionY() {
        return rayGeometry.rayDirectionY();
    }

    @Override
    public float directionZ() {
        return rayGeometry.rayDirectionZ();
    }

    // no column loaded = treat as full sun
    @Override
    public int level(int blockX, int blockY, int blockZ) {
        LightColumn column= columnGrid.get(blockX >> 4, blockZ >> 4);
        return column == null ? LightLevel.FULL : column.level(blockX, blockY, blockZ);
    }

    @Override
    public int level(int blockX, int blockY, int blockZ, LightCursor cursor){
        LightColumn column = cursor.lookup(columnGrid, blockX >> 4, blockZ >> 4);
        return column == null ? LightLevel.FULL : column.level(blockX, blockY, blockZ);
    }

    // light arriving at this block = level one step toward the sun, drifted sideways by the ray slope
    @Override
    public int incoming(int blockX, int blockY, int blockZ){
        int stepDirection = rayGeometry.stepDirection();
        int alongAxis = marchAxis.along(blockX, blockY, blockZ);

        int shiftP = rayGeometry.shiftP(alongAxis);
        int shiftQ = rayGeometry.shiftQ(alongAxis);
        return switch (marchAxis) {
            case X -> level(blockX + stepDirection, blockY + shiftP, blockZ + shiftQ);
            case Y -> level(blockX + shiftP, blockY + stepDirection, blockZ + shiftQ);
            case Z -> level(blockX + shiftP, blockY + shiftQ, blockZ + stepDirection);
        };
    }

    // lit = nothing stale in the section or any of the 26 around it (only matters while work is pending)
    public boolean isLit(long sectionKey) {
        if (!hasPending()) return true;
        int sectionX = SectionKey.x(sectionKey);
        int sectionY = SectionKey.y(sectionKey);

        int sectionZ = SectionKey.z(sectionKey);
        for(int deltaX = -1; deltaX <= 1; deltaX++){
            for(int deltaY = -1; deltaY <= 1; deltaY++) {
                for(int deltaZ = -1; deltaZ <= 1; deltaZ++) {
                    if(columnGrid.isStale(SectionKey.pack(sectionX + deltaX, sectionY + deltaY, sectionZ + deltaZ))) return false;
                }
            }
        }
        return true;
    }

    // queues every loaded chunk inside the radius around the center
    public void initialize(int centerChunkX, int centerChunkZ, int chunkRadius) {
        for (int deltaX = -chunkRadius; deltaX <= chunkRadius; deltaX++){
            for(int deltaZ = -chunkRadius; deltaZ <= chunkRadius; deltaZ++){
                if(lightWorld.isChunkLoaded(centerChunkX + deltaX, centerChunkZ + deltaZ)) addChunk(centerChunkX + deltaX, centerChunkZ + deltaZ);
            }
        }
        // closest chunks first so stuff around the player lights up before the far edge
        orderedQueue.sort((chunkA, chunkB) -> Long.compare(distanceSquared(chunkA, centerChunkX, centerChunkZ), distanceSquared(chunkB, centerChunkX, centerChunkZ)));
    }

    public void chunkLoaded(int chunkX, int chunkZ){
        addChunk(chunkX, chunkZ);
    }

    public void chunkUnloaded(int chunkX, int chunkZ) {
        columnGrid.remove(chunkX, chunkZ);
    }

    public void blockChanged(int blockX, int blockY, int blockZ){
        int sectionX = blockX >> 4;
        int sectionY = blockY >> 4;
        int sectionZ = blockZ >> 4;
        markUrgent(sectionX, sectionY, sectionZ);

        int edgeMask = BoundaryMask.edges(blockX & 15, blockY & 15, blockZ & 15);

        // block near a section border -> neighbours on that side need a remesh too
        if(edgeMask != 0) dirtySections.addAround(sectionX,sectionY, sectionZ,edgeMask);
    }

    // runs quite well on any render distance now
    public void run(long budgetNanos, int centerChunkX, int centerChunkZ, int chunkRadius){
        // budget is soft, a section that already started never gets interrupted so it can overrun a bit
        long startNanos = System.nanoTime();
        long orderedDeadlineNanos = startNanos + budgetNanos;

        // block edits get 3x the time so placing a block doesnt sit behind the big queue
        // urgent edits are drained before the ordered queue and again after every ordered section, so a block change never waits behind a whole chunk
        long urgentDeadlineNanos = startNanos + budgetNanos * 3L;
        drainUrgent(urgentDeadlineNanos);
        while (!orderedQueue.isDrained() && System.nanoTime() < orderedDeadlineNanos) {
            long chunkKey = orderedQueue.peek();

            LightColumn column = columnGrid.get(ChunkKey.x(chunkKey), ChunkKey.z(chunkKey));
            int staleIndex = column == null ? -1 : column.firstStale();
            if (staleIndex < 0) {
                orderedQueue.skip();
                continue;
            }
            compute(column.chunkX(), column.minSection() + staleIndex, column.chunkZ(), 0);

            drainUrgent(urgentDeadlineNanos);
        }
        orderedQueue.compact();
        flushDirty(centerChunkX, centerChunkZ, chunkRadius);
    }

    private static long distanceSquared(long packedChunkKey, int centerChunkX, int centerChunkZ) {
        long chunkDeltaX = ChunkKey.x(packedChunkKey) - centerChunkX;

        long chunkDeltaZ = ChunkKey.z(packedChunkKey) - centerChunkZ;
        return chunkDeltaX * chunkDeltaX + chunkDeltaZ * chunkDeltaZ;
    }

    private boolean hasPending() {
        return !orderedQueue.isDrained() || !urgentQueue.isDrained();
    }

    private void addChunk(int chunkX, int chunkZ){
        int worldMinSection = lightWorld.minSection();
        int worldSectionCount = lightWorld.sectionCount();
        LightColumn column=columnGrid.get(chunkX, chunkZ);

        // world height changed (or first time), throw the old column away and start fresh
        if(column == null || column.minSection() != worldMinSection || column.sectionCount() != worldSectionCount){
            column = new LightColumn(chunkX, chunkZ, worldMinSection, worldSectionCount);
            columnGrid.put(column);
        }

        //every section is forced as well as stale, so the first compute of a fresh column always asks for a remesh even when the light ends up identical
        boolean anySectionMarkedStale = false;

        for (int i = 0; i < worldSectionCount; i++) {
            if(column.markStale(i)) anySectionMarkedStale = true;
            column.markForced(i);
        }
        if (anySectionMarkedStale) orderedQueue.add(ChunkKey.pack(chunkX, chunkZ));
    }

    private void markUrgent(int sectionX, int sectionY, int sectionZ) {
        LightColumn column = columnGrid.get(sectionX, sectionZ);
        if(column == null) return;
        int sectionIndex = sectionY - column.minSection();
        if (column.contains(sectionIndex) && column.markStale(sectionIndex)) urgentQueue.add(SectionKey.pack(sectionX, sectionY, sectionZ));
    }

    private void drainUrgent(long urgentDeadlineNanos) {
        while (!urgentQueue.isDrained() && System.nanoTime() < urgentDeadlineNanos){
            long sectionKey = urgentQueue.poll();
            // might have been recomputed already as someone elses upstream, so check stale again
            if (columnGrid.isStale(sectionKey)) compute(SectionKey.x(sectionKey), SectionKey.y(sectionKey), SectionKey.z(sectionKey), 0);
        }
        urgentQueue.compact();
    }

    // remesh requests for changed sections inside the view radius, then clears the set. the ones outside just get dropped
    private void flushDirty(int centerChunkX, int centerChunkZ, int chunkRadius) {
        if(dirtySections.isEmpty()) return;
        int minSectionY = lightWorld.minSection();
        int maxSectionY = minSectionY + lightWorld.sectionCount();
        LongIterator dirtyIterator = dirtySections.iterator();

        while(dirtyIterator.hasNext()) {
            long sectionKey = dirtyIterator.nextLong();
            int sectionX = SectionKey.x(sectionKey);
            int sectionY = SectionKey.y(sectionKey);
            int sectionZ = SectionKey.z(sectionKey);

            if (Math.abs(sectionX - centerChunkX) > chunkRadius || Math.abs(sectionZ - centerChunkZ) > chunkRadius) continue;
            if(sectionY < minSectionY || sectionY >= maxSectionY) continue;
            if(columnGrid.get(sectionX, sectionZ) == null) continue;
            lightWorld.requestRemesh(sectionX, sectionY, sectionZ);
        }

        dirtySections.clear();
    }

    // recomputes one section. upstream ones go first (capped by MAX_DEPTH), then it propagates from the neighbour layers
    // if the result changed the downstream sections are outdated and the neighbours need a remesh
    private void compute(int sectionX, int sectionY, int sectionZ, int upstreamDepth){
        LightColumn column = columnGrid.get(sectionX, sectionZ);

        if (column == null) return;
        int sectionIndex = sectionY - column.minSection();

        // stale gets cleared up here so resolveUpstream cant loop back into this same section,
        if(!column.contains(sectionIndex) || !column.clearStale(sectionIndex)) return;
        boolean wasForced = column.clearForced(sectionIndex);

        if(!lightWorld.isChunkLoaded(sectionX, sectionZ)) return;

        // upstream sections have to be done first or we light off old data
        if(upstreamDepth < MAX_DEPTH) resolveUpstream(sectionX, sectionY, sectionZ, upstreamDepth);
        neighborLayers.gather(columnGrid, rayGeometry, sectionX,sectionY, sectionZ);

        SectionOpacity sectionOpacity = lightWorld.section(sectionX, sectionY, sectionZ);
        if (sectionOpacity == null) return;
        boolean isEmptySpace = sectionOpacity.isEmpty();
        boolean isSolidBlock = !isEmptySpace && sectionOpacity.isFullyOpaque();
        NibbleLayer previousLayer = column.layer(sectionIndex);

        NibbleLayer recomputedLayer = sectionPropagator.propagate(rayGeometry, sectionOpacity, isEmptySpace, isSolidBlock, neighborLayers,
                marchAxis.along(sectionX, sectionY,sectionZ) << 4, previousLayer);

        if(recomputedLayer != previousLayer) {
            int changedFaces = BoundaryMask.between(previousLayer, recomputedLayer);
            column.publish(sectionIndex, recomputedLayer);
            invalidateDownstream(sectionX, sectionY, sectionZ);
            dirtySections.addAround(sectionX, sectionY, sectionZ, changedFaces);
        } else if (wasForced && !isEmptySpace && !isSolidBlock){
            // light is the same but it was force marked (chunk just got added), still queue the remesh
            dirtySections.add(sectionX, sectionY, sectionZ);
        }
    }

    private void resolveUpstream(int sectionX, int sectionY, int sectionZ, int upstreamDepth) {
        SectionOffsets upstreamOffsets = rayGeometry.upstream();
        for(int offsetIndex = 0; offsetIndex < upstreamOffsets.size; offsetIndex++){
            long sectionKey = marchAxis.sectionOffset(sectionX,sectionY, sectionZ, upstreamOffsets.along[offsetIndex], upstreamOffsets.lateralP[offsetIndex], upstreamOffsets.lateralQ[offsetIndex]);
            if (columnGrid.isStale(sectionKey)) compute(SectionKey.x(sectionKey), SectionKey.y(sectionKey), SectionKey.z(sectionKey), upstreamDepth + 1);
        }
    }

    // sections the light flows into now have outdated input, queue them as urgent
    private void invalidateDownstream(int sectionX, int sectionY, int sectionZ) {
        SectionOffsets downstreamOffsets = rayGeometry.downstream();

        for (int offsetIndex = 0; offsetIndex < downstreamOffsets.size; offsetIndex++) {
            long sectionKey = marchAxis.sectionOffset(sectionX, sectionY, sectionZ, downstreamOffsets.along[offsetIndex], downstreamOffsets.lateralP[offsetIndex], downstreamOffsets.lateralQ[offsetIndex]);
            markUrgent(SectionKey.x(sectionKey), SectionKey.y(sectionKey), SectionKey.z(sectionKey));
        }
    }
}