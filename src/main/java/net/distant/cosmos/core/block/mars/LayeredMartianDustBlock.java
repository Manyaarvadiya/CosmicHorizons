package net.distant.cosmos.core.block.mars;

import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class LayeredMartianDustBlock extends SnowLayerBlock {
    public LayeredMartianDustBlock() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .sound(SoundType.SAND)
                .strength(0.5f)
                .requiresCorrectToolForDrops()
                .noOcclusion()
        );
    }
}