package net.distant.cosmos.datagen;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class CosmosBlockTagsProvider extends BlockTagsProvider {

    public CosmosBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                   @Nullable ExistingFileHelper fileHelper) {
        super(output, lookupProvider, CosmosMod.MODID, fileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // tools
        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                // lunar
                .add(CosmosBlocks.LUNAR_COBBLESTONE.get(),
                        CosmosBlocks.ANORTHITE.get(),
                        CosmosBlocks.LUNAR_RUBBLE.get(),
                        CosmosBlocks.CRUSHED_BASALT.get(),
                        CosmosBlocks.BASALT_SPIKE.get(),

                        CosmosBlocks.LUNAR_IRON_ORE.get(),
                        CosmosBlocks.BASALT_IRON_ORE.get(),
                        CosmosBlocks.LUNAR_GOLD_ORE.get(),
                        CosmosBlocks.BASALT_GOLD_ORE.get(),
                        CosmosBlocks.BASALT_TITANIUM_ORE.get(),

                        CosmosBlocks.BRECCIA.get(),
                        CosmosBlocks.POLISHED_BRECCIA.get(),
                        CosmosBlocks.CHISELED_BRECCIA.get(),
                        CosmosBlocks.BRECCIA_BRICKS.get(),
                        CosmosBlocks.CRACKED_BRECCIA_BRICKS.get(),
                        CosmosBlocks.BRECCIA_PILLAR.get(),

                        CosmosBlocks.LUNAR_REGOLITH.get(),
                        CosmosBlocks.POLISHED_LUNAR_REGOLITH.get(),
                        CosmosBlocks.CHISELED_LUNAR_REGOLITH.get(),
                        CosmosBlocks.LUNAR_REGOLITH_BRICKS.get(),
                        CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS.get(),
                        CosmosBlocks.LUNAR_REGOLITH_PILLAR.get(),

                        CosmosBlocks.LUNAR_STONE.get(),
                        CosmosBlocks.PACKED_LUNAR_STONE.get(),
                        CosmosBlocks.POLISHED_LUNAR_STONE.get(),
                        CosmosBlocks.CHISELED_LUNAR_STONE.get(),
                        CosmosBlocks.LUNAR_STONE_BRICKS.get(),
                        CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS.get(),
                        CosmosBlocks.LUNAR_STONE_PILLAR.get())
                // martian
                .add(CosmosBlocks.DRY_ICE.get(),

                        CosmosBlocks.MARTIAN_STONE.get(),
                        CosmosBlocks.MARTIAN_COBBLESTONE.get(),
                        CosmosBlocks.OCHRE_REGOLITH.get(),

                        CosmosBlocks.RUSTED_TUFF.get(),
                        CosmosBlocks.RUST_SHALE.get(),
                        CosmosBlocks.MARTIAN_SCORIA.get(),
                        CosmosBlocks.MARTIAN_GABBRO.get(),

                        CosmosBlocks.REDSTONE_POWDER.get(),
                        CosmosBlocks.RUBITITE.get(),
                        CosmosBlocks.REDROCK.get(),
                        CosmosBlocks.BLOODSLATE.get(),
                        CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE.get(),

                        CosmosBlocks.FERRIC_STONE.get(),
                        CosmosBlocks.FERRIC_HUSK.get(),

                        CosmosBlocks.HEMATITE.get(),
                        CosmosBlocks.WEATHERED_HEMATITE.get(),
                        CosmosBlocks.OXIDIZED_HEMATITE.get(),

                        CosmosBlocks.SLAGSLATE.get(),
                        CosmosBlocks.SLAGSLATE_BRICKS.get(),
                        CosmosBlocks.SLAGSLATE_TILES.get(),
                        CosmosBlocks.FLAKING_SLAGSLATE.get(),
                        CosmosBlocks.FROSTED_SLAGSLATE.get(),
                        CosmosBlocks.JAGGED_SLAGSLATE.get(),

                        CosmosBlocks.SLAGSLATE_IRON_ORE.get(),
                        CosmosBlocks.SLAGSLATE_TITANIUM_ORE.get(),
                        CosmosBlocks.SLAGSLATE_NICKEL_ORE.get(),

                        CosmosBlocks.UMBER_BASALT.get(),
                        CosmosBlocks.UMBER_BASALT_BRICKS.get(),
                        CosmosBlocks.UMBER_BASALT_PILLAR.get(),

                        CosmosBlocks.UMBER_IRON_ORE.get(),
                        CosmosBlocks.UMBER_TITANIUM_ORE.get(),
                        CosmosBlocks.UMBER_NICKEL_ORE.get(),

                        CosmosBlocks.MARTIAN_SCULPTURE.get())
                // venusian
                .add(CosmosBlocks.PYROCLASTIC_STONE.get(),
                        CosmosBlocks.SCORCHED_STONE.get(),
                        CosmosBlocks.SEARED_STONE.get(),

                        CosmosBlocks.ASHSTONE.get(),
                        CosmosBlocks.ASH_BASALT.get(),
                        CosmosBlocks.POLISHED_ASHSTONE.get(),
                        CosmosBlocks.CHISELED_ASHSTONE.get(),
                        CosmosBlocks.ASHSTONE_BRICKS.get(),
                        CosmosBlocks.CRACKED_ASHSTONE_BRICKS.get(),
                        CosmosBlocks.ASHSTONE_PILLAR.get(),

                        CosmosBlocks.BLISTERSTONE.get(),
                        CosmosBlocks.POLISHED_BLISTERSTONE.get(),
                        CosmosBlocks.CHISELED_BLISTERSTONE.get(),
                        CosmosBlocks.BLISTERSTONE_BRICKS.get(),
                        CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS.get(),
                        CosmosBlocks.BLISTERSTONE_PILLAR.get(),

                        CosmosBlocks.VENUSIAN_BASALT.get(),
                        CosmosBlocks.POLISHED_VENUSIAN_BASALT.get(),
                        CosmosBlocks.CHISELED_VENUSIAN_BASALT.get(),
                        CosmosBlocks.VENUSIAN_BASALT_BRICKS.get(),
                        CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS.get(),
                        CosmosBlocks.VENUSIAN_BASALT_PILLAR.get())
                // mercurian
                .add(CosmosBlocks.IRON_SLITSTONE.get(),
                        CosmosBlocks.IRON_VEINSTONE.get(),

                        CosmosBlocks.MERCURIAN_BASALT.get(),
                        CosmosBlocks.POLISHED_MERCURIAN_BASALT.get(),
                        CosmosBlocks.CHISELED_MERCURIAN_BASALT.get(),
                        CosmosBlocks.MERCURIAN_BASALT_BRICKS.get(),
                        CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS.get(),
                        CosmosBlocks.MERCURIAN_BASALT_PILLAR.get(),

                        CosmosBlocks.MERCURIAN_REGOLITH.get(),
                        CosmosBlocks.POLISHED_MERCURIAN_REGOLITH.get(),
                        CosmosBlocks.CHISELED_MERCURIAN_REGOLITH.get(),
                        CosmosBlocks.MERCURIAN_REGOLITH_BRICKS.get(),
                        CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS.get(),
                        CosmosBlocks.MERCURIAN_REGOLITH_PILLAR.get(),

                        CosmosBlocks.MERCURIAN_STONE.get(),
                        CosmosBlocks.POLISHED_MERCURIAN_STONE.get(),
                        CosmosBlocks.CHISELED_MERCURIAN_STONE.get(),
                        CosmosBlocks.MERCURIAN_STONE_BRICKS.get(),
                        CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS.get(),
                        CosmosBlocks.MERCURIAN_STONE_PILLAR.get())
                // titan
                .add(CosmosBlocks.FRACTURED_BASALT.get(),
                        CosmosBlocks.POLISHED_FRACTURED_BASALT.get(),
                        CosmosBlocks.CHISELED_FRACTURED_BASALT.get(),
                        CosmosBlocks.FRACTURED_BASALT_BRICKS.get(),
                        CosmosBlocks.SHATTERED_BASALT_BRICKS.get(),
                        CosmosBlocks.FRACTURED_BASALT_PILLAR.get(),
                        CosmosBlocks.FRACTURED_BASALT_TILES.get(),
                        CosmosBlocks.SHATTERED_BASALT_TILES.get(),

                        CosmosBlocks.VOLCANIC_SANDSTONE.get(),
                        CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE.get(),
                        CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE.get(),
                        CosmosBlocks.CUT_VOLCANIC_SANDSTONE.get())
                // pluto
                .add(CosmosBlocks.PACKED_RED_SNOW.get())
                // europa
                .add(CosmosBlocks.BRASH_ICE.get(),
                        CosmosBlocks.POLISHED_BRASH_ICE.get(),
                        CosmosBlocks.CHISELED_BRASH_ICE.get(),
                        CosmosBlocks.BRASH_ICE_BRICKS.get(),
                        CosmosBlocks.CRACKED_BRASH_ICE.get(),
                        CosmosBlocks.CRACKED_BRASH_ICE_BRICKS.get(),
                        CosmosBlocks.BRASH_ICE_PILLAR.get(),

                        CosmosBlocks.SOFT_ICE.get(),
                        CosmosBlocks.SOFT_ICE_BRICKS.get(),
                        CosmosBlocks.DENSE_ICE.get(),
                        CosmosBlocks.SLEET_ICE.get())
                // material
                .add(CosmosBlocks.STEEL_BLOCK.get(),
                        CosmosBlocks.CUT_STEEL_BLOCK.get(),
                        CosmosBlocks.FOLDED_STEEL_BLOCK.get(),
                        CosmosBlocks.GROOVED_STEEL_BLOCK.get(),
                        CosmosBlocks.PITTED_STEEL_BLOCK.get(),
                        CosmosBlocks.RIVETED_STEEL_BLOCK.get(),
                        CosmosBlocks.STEEL_SCAFFOLDING.get(),

                        CosmosBlocks.BLASTPROOF_GLASS.get(),

                        CosmosBlocks.RAW_NICKEL_BLOCK.get(),
                        CosmosBlocks.NICKEL_BLOCK.get(),
                        CosmosBlocks.POLISHED_NICKEL.get(),
                        CosmosBlocks.NICKEL_PLATING.get(),
                        CosmosBlocks.NICKEL_TILES.get(),
                        CosmosBlocks.CHISELED_NICKEL.get(),
                        CosmosBlocks.NICKEL_SHIELDING.get(),

                        CosmosBlocks.CHARGED_QUARTZ_BASE.get(),
                        CosmosBlocks.CHARGED_QUARTZ.get(),
                        CosmosBlocks.PURE_CHARGED_QUARTZ_BASE.get(),
                        CosmosBlocks.PURE_CHARGED_QUARTZ.get(),

                        CosmosBlocks.CHARGED_QUARTZ_FRAGMENT_BASE.get(),
                        CosmosBlocks.CHARGED_QUARTZ_FRAGMENT.get(),
                        CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT_BASE.get(),
                        CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT.get(),
                        CosmosBlocks.FLAG.get(),
                        CosmosBlocks.FLAG_TOP.get(),

                        CosmosBlocks.GRAPHITE_BLOCK.get(),
                        CosmosBlocks.CARBON_BLOCK.get(),
                        CosmosBlocks.IRON_RICH_DEEPSLATE.get());

        tag(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(CosmosBlocks.LUNAR_DUST.get(),
                        CosmosBlocks.MARTIAN_DUST.get(),
                        CosmosBlocks.MARTIAN_CLAY.get(),
                        CosmosBlocks.MARTIAN_DUST_LAYERS.get(),
                        CosmosBlocks.SCORCHED_DUST.get(),
                        CosmosBlocks.VOLCANIC_SAND.get(),
                        CosmosBlocks.RED_SNOW.get());

        // tool tiers
        tag(BlockTags.NEEDS_STONE_TOOL)
                .add(CosmosBlocks.LUNAR_IRON_ORE.get(),
                        CosmosBlocks.BASALT_IRON_ORE.get(),
                        CosmosBlocks.SLAGSLATE_IRON_ORE.get(),
                        CosmosBlocks.UMBER_IRON_ORE.get(),
                        CosmosBlocks.IRON_RICH_DEEPSLATE.get());

        tag(BlockTags.NEEDS_IRON_TOOL)
                .add(CosmosBlocks.LUNAR_GOLD_ORE.get(),
                        CosmosBlocks.BASALT_GOLD_ORE.get(),
                        CosmosBlocks.BASALT_TITANIUM_ORE.get(),
                        CosmosBlocks.SLAGSLATE_TITANIUM_ORE.get(),
                        CosmosBlocks.UMBER_TITANIUM_ORE.get(),
                        CosmosBlocks.STEEL_BLOCK.get(),
                        CosmosBlocks.CUT_STEEL_BLOCK.get(),
                        CosmosBlocks.FOLDED_STEEL_BLOCK.get(),
                        CosmosBlocks.GROOVED_STEEL_BLOCK.get(),
                        CosmosBlocks.PITTED_STEEL_BLOCK.get(),
                        CosmosBlocks.RIVETED_STEEL_BLOCK.get(),
                        CosmosBlocks.STEEL_SCAFFOLDING.get(),
                        CosmosBlocks.BLASTPROOF_GLASS.get(),
                        CosmosBlocks.GRAPHITE_BLOCK.get(),
                        CosmosBlocks.CARBON_BLOCK.get());

        tag(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(CosmosBlocks.SLAGSLATE_NICKEL_ORE.get(),
                        CosmosBlocks.UMBER_NICKEL_ORE.get());

        // moon worldgen
        tag(CosmosBlocks.TAGS.MOON_UNDERGROUND_BLOCKS)
                .add(CosmosBlocks.LUNAR_STONE.get(),
                        CosmosBlocks.LUNAR_REGOLITH.get(),
                        CosmosBlocks.BRECCIA.get(),
                        CosmosBlocks.ANORTHITE.get(),
                        CosmosBlocks.LUNAR_COBBLESTONE.get(),
                        CosmosBlocks.CRUSHED_BASALT.get());

        tag(CosmosBlocks.TAGS.MOON_BOILED_FIELDS_SURFACE_BLOCKS)
                .add(CosmosBlocks.LUNAR_REGOLITH.get(),
                        CosmosBlocks.BRECCIA.get());

        tag(CosmosBlocks.TAGS.MOON_JAGGED_LANDS_SURFACE_BLOCKS)
                .add(CosmosBlocks.LUNAR_DUST.get(),
                        CosmosBlocks.LUNAR_RUBBLE.get());
    }
}