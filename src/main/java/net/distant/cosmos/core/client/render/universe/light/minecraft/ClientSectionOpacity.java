package net.distant.cosmos.core.client.render.universe.light.minecraft;


import net.distant.cosmos.api.universe.light.SectionOpacity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class ClientSectionOpacity implements SectionOpacity {

    private LevelChunkSection boundSection;
    // remembers the last state, neighbouring blocks are usually the same so the lookup gets skipped
    private BlockState lastBlockState;
    private int lastOpacity;


    ClientSectionOpacity bind(LevelChunkSection sectionToBind) {
        boundSection = sectionToBind;
        lastBlockState = null;
        return this;
    }

    @Override
    public boolean isEmpty(){
        return boundSection.hasOnlyAir();
    }

    // maybeHas came from reading LevelChunkSection and the palette code, didnt know it existed before
    // no block in the section thats less than full opacity = solid
    @Override
    public boolean isFullyOpaque() {
        return !boundSection.maybeHas(BlockSunOpacity.NOT_FULL);
    }

    @Override
    public boolean hasOccluders(){
        return boundSection.maybeHas(BlockSunOpacity.OCCLUDES);
    }

    @Override
    public int opacityAt(int localX, int localY, int localZ) {
        BlockState blockStateAtCell=boundSection.getBlockState(localX, localY, localZ);
        if(blockStateAtCell != lastBlockState){
            lastBlockState = blockStateAtCell;
            lastOpacity = BlockSunOpacity.of(blockStateAtCell);
        }
        return lastOpacity;
    }
}
