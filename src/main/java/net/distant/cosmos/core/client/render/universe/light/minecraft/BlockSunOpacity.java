package net.distant.cosmos.core.client.render.universe.light.minecraft;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.function.Predicate;

@OnlyIn(Dist.CLIENT)
public final class BlockSunOpacity {

    // keyed by reference, blockstates are unique objects so no need for equals / hash
    private static final Reference2IntOpenHashMap<BlockState> CACHE = new Reference2IntOpenHashMap<>();

    static {
        // -1 = not computed yet (real values are 0 to15)
        CACHE.defaultReturnValue(-1);
    }
    public static final Predicate<BlockState> OCCLUDES = blockState -> of(blockState) > 0;
    public static final Predicate<BlockState> NOT_FULL = blockState -> of(blockState) < LightLevel.FULL;

    private BlockSunOpacity() {
    }
    public static int of(BlockState blockState) {
        int cachedVal = CACHE.getInt(blockState);
        if(cachedVal >= 0) return cachedVal;
        int freshlyComputed = compute(blockState);
        CACHE.put(blockState, freshlyComputed);
        return freshlyComputed;
    }
    public static void clear() {
        CACHE.clear();
    }

    // vanilla light block first, then for stuff that isnt full (slabs, stairs, leaves..) bump it up by how much of the cube the shape fills
    private static int compute(BlockState blockState) {
        int vanillaOpacity;
        try {
            vanillaOpacity = blockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (RuntimeException oops) {
            // getLightBlock can throw with no real world (modded blocks mostly), fall back to canOcclude
            vanillaOpacity = blockState.canOcclude() ? LightLevel.FULL : LightLevel.NONE;
        }
        if (vanillaOpacity >= LightLevel.FULL) return LightLevel.FULL;
        if(blockState.isAir() || (!blockState.canOcclude() && !blockState.hasBlockEntity())) return vanillaOpacity;

        VoxelShape blockShape;
        try {
            blockShape = blockState.getShape(EmptyBlockGetter.INSTANCE,BlockPos.ZERO);
        } catch(RuntimeException weirdModErr){
            return vanillaOpacity;
        }
        if(blockShape.isEmpty()) return vanillaOpacity;
        // had to google the 1 element array thing, lambdas and locals are annoying
        // 1 element array cuz a lambda cant change a plain local, adds up the volume of every box in the shape
        double[] volumeBox = new double[1];
        blockShape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> volumeBox[0] += (maxX - minX)*(maxY - minY)*(maxZ - minZ));
        int partialOpacity = (int) Math.round(Math.min(1.0D, volumeBox[0]) * LightLevel.FULL * LightSettings.partialOpacityScale);
        return Math.max(vanillaOpacity, Math.min(LightLevel.FULL, partialOpacity));
    }
}
