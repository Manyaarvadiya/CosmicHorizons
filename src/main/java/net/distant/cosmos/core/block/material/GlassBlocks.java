package net.distant.cosmos.core.block.material;

import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class GlassBlocks {

    public static class Blastproof extends GlassBlock {

        public Blastproof() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .sound(SoundType.GLASS)
                    // same hardness as vanilla glass (easy to break by hand),
                    // but explosion resistance is effectively indestructible
                    .strength(0.3f, 1200.0f)
                    .noOcclusion()
                    .isValidSpawn((state, world, pos, entity) -> false)
                    .isRedstoneConductor((state, world, pos) -> false)
                    .isSuffocating((state, world, pos) -> false)
                    .isViewBlocking((state, world, pos) -> false)
            );
        }
    }
}