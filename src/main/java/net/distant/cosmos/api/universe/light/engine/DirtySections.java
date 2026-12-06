package net.distant.cosmos.api.universe.light.engine;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.distant.cosmos.api.universe.light.engine.storage.SectionKey;

final class DirtySections {

    // packed section keys that need a remesh, set so the same section isnt queued 20 times
    private final LongOpenHashSet dirtySectionKeys = new LongOpenHashSet();

    boolean isEmpty(){
        return dirtySectionKeys.isEmpty();
    }
    LongIterator iterator(){
        return dirtySectionKeys.iterator();
    }

    void clear() {
        dirtySectionKeys.clear();
    }

    void add(int sectionX, int sectionY, int sectionZ){
        dirtySectionKeys.add(SectionKey.pack(sectionX, sectionY, sectionZ));
    }

    // adds the section itself plus only the neighbours on faces the mask says changed
    void addAround(int sectionX, int sectionY, int sectionZ, int changedFaceMask){
        add(sectionX, sectionY, sectionZ);
        for (int deltaX = -1; deltaX <= 1; deltaX++) {
            if(deltaX < 0 && (changedFaceMask & BoundaryMask.MINUS_X) == 0) continue;
            if (deltaX > 0 && (changedFaceMask & BoundaryMask.PLUS_X) == 0) continue;
            for(int deltaY = -1; deltaY <= 1; deltaY++){
                if (deltaY < 0 && (changedFaceMask & BoundaryMask.MINUS_Y) == 0) continue;
                if(deltaY > 0 && (changedFaceMask & BoundaryMask.PLUS_Y) == 0) continue;
                for(int deltaZ = -1; deltaZ <= 1; deltaZ++) {
                    if (deltaZ < 0 && (changedFaceMask & BoundaryMask.MINUS_Z) == 0) continue;
                    if (deltaZ > 0 && (changedFaceMask & BoundaryMask.PLUS_Z) == 0) continue;
                    // (0,0,0) is the section we already added up top
                    if ((deltaX | deltaY | deltaZ) != 0) add(sectionX + deltaX,sectionY + deltaY, sectionZ + deltaZ);
                }
            }
        }
    }
}
