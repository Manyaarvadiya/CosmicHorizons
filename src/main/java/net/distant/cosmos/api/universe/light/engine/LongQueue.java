package net.distant.cosmos.api.universe.light.engine;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongComparator;

final class LongQueue {

    // plain list + a head index, nothing is ever removed from the front. cheaper than a real deque,
    // dont need anything fancy here
    private final LongArrayList packedKeys = new LongArrayList();
    private int headIndex;
    void add(long packedKey){
        packedKeys.add(packedKey);
    }

    boolean isDrained() {
        return headIndex >= packedKeys.size();
    }

    long peek() {
        return packedKeys.getLong(headIndex);
    }

    long poll() {
        return packedKeys.getLong(headIndex++);
    }

    void skip(){
        headIndex++;
    }

    // only resets once everything was consumed, otherwise head would point at the wrong stuff
    void compact(){
        if(headIndex >= packedKeys.size()) {
            packedKeys.clear();
            headIndex = 0;
        }
    }

    void sort(LongComparator comparator){
        packedKeys.sort(comparator);
    }
}
