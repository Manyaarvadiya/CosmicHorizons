package net.distant.cosmos.core.weather;

import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockRotProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

// placer for the meteor nbts like after the impact
public final class CosmosStructurePlacer {

    private static final Vec3i[] SIZES = {new Vec3i(3, 2, 3), new Vec3i(5, 4, 4), new Vec3i(6, 5, 6)};

    private CosmosStructurePlacer() {}

    public static void place(ServerLevel serverLevel, BlockPos position, MeteorType type, Vec3 flat, RandomSource random) {
        StructureTemplate template = serverLevel.getStructureManager().getOrCreate(type.structure());
        // turns the structure to face the way the meteor was flying
        // for god sake i cant get this to work so  just have whats there
        Rotation rotation = Math.abs(flat.x) >= Math.abs(flat.z)
                ? (flat.x >= 0 ? Rotation.NONE : Rotation.CLOCKWISE_180)
                : (flat.z >= 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90);
        Vec3i size = SIZES[type.tier - 1];

        // width and depth swap when its turned sideways
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int width = swapped ? -size.getZ() : size.getX();
        int columnDepth = swapped ? -size.getX() : size.getZ();
        BlockPos origin = position.offset(-(width / 2), -(size.getY() / 2) + 1, -(columnDepth / 2));

        // blockrot 0.92 keeps about 92% of the blocks so it looks old and broken
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .addProcessor(new BlockRotProcessor(0.92f))
                .setIgnoreEntities(true);

        // flag 2 is client update only, no neighbour updates
        template.placeInWorld(serverLevel,origin, BlockPos.ZERO, settings, random, 2);
    }
}
