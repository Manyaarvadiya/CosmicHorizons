package net.distant.cosmos.datagen;

import net.distant.cosmos.core.registry.CosmosBlocks;
import net.distant.cosmos.core.registry.CosmosItems;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class CosmosLootTableProvider extends LootTableProvider {

    public CosmosLootTableProvider(PackOutput output) {
        super(output, Set.of(), List.of(new SubProviderEntry(CosmosBlockLoot::new, LootContextParamSets.BLOCK)));
    }

    @Override
    protected void validate(Map<ResourceLocation, LootTable> map, ValidationContext ctx) {}

    public static class CosmosBlockLoot extends BlockLootSubProvider {

        protected CosmosBlockLoot() {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags());
        }

        @Override
        protected void generate() {
            // lunar
            dropSelf(CosmosBlocks.LUNAR_DUST.get());
            dropSelf(CosmosBlocks.LUNAR_COBBLESTONE.get());
            dropSelf(CosmosBlocks.ANORTHITE.get());
            dropSelf(CosmosBlocks.LUNAR_RUBBLE.get());
            dropSelf(CosmosBlocks.CRUSHED_BASALT.get());
            // both halves drop one
            dropSelf(CosmosBlocks.BASALT_SPIKE.get());

            oreDrop(CosmosBlocks.LUNAR_IRON_ORE.get(), Items.RAW_IRON);
            oreDrop(CosmosBlocks.BASALT_IRON_ORE.get(), Items.RAW_IRON);
            oreDrop(CosmosBlocks.LUNAR_GOLD_ORE.get(), Items.RAW_GOLD);
            oreDrop(CosmosBlocks.BASALT_GOLD_ORE.get(), Items.RAW_GOLD);
            oreDrop(CosmosBlocks.BASALT_TITANIUM_ORE.get(), CosmosItems.RAW_TITANIUM.get());

            dropSelf(CosmosBlocks.BRECCIA.get());
            dropSelf(CosmosBlocks.POLISHED_BRECCIA.get());
            dropSelf(CosmosBlocks.CHISELED_BRECCIA.get());
            dropSelf(CosmosBlocks.BRECCIA_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_BRECCIA_BRICKS.get());
            dropSelf(CosmosBlocks.BRECCIA_PILLAR.get());

            dropSelf(CosmosBlocks.LUNAR_REGOLITH.get());
            dropSelf(CosmosBlocks.POLISHED_LUNAR_REGOLITH.get());
            dropSelf(CosmosBlocks.CHISELED_LUNAR_REGOLITH.get());
            dropSelf(CosmosBlocks.LUNAR_REGOLITH_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS.get());
            dropSelf(CosmosBlocks.LUNAR_REGOLITH_PILLAR.get());

            dropSelf(CosmosBlocks.LUNAR_STONE.get());
            dropSelf(CosmosBlocks.PACKED_LUNAR_STONE.get());
            dropSelf(CosmosBlocks.POLISHED_LUNAR_STONE.get());
            dropSelf(CosmosBlocks.CHISELED_LUNAR_STONE.get());
            dropSelf(CosmosBlocks.LUNAR_STONE_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS.get());
            dropSelf(CosmosBlocks.LUNAR_STONE_PILLAR.get());

            // martian
            dropSelf(CosmosBlocks.DRY_ICE.get());
            dropSelf(CosmosBlocks.MARTIAN_DUST.get());
            dropSelf(CosmosBlocks.MARTIAN_CLAY.get());
            dropSelf(CosmosBlocks.MARTIAN_DUST_LAYERS.get());

            dropSelf(CosmosBlocks.MARTIAN_STONE.get());
            dropSelf(CosmosBlocks.MARTIAN_COBBLESTONE.get());
            dropSelf(CosmosBlocks.OCHRE_REGOLITH.get());

            dropSelf(CosmosBlocks.RUSTED_TUFF.get());
            dropSelf(CosmosBlocks.RUST_SHALE.get());
            dropSelf(CosmosBlocks.MARTIAN_SCORIA.get());
            dropSelf(CosmosBlocks.MARTIAN_GABBRO.get());

            dropSelf(CosmosBlocks.REDSTONE_POWDER.get());
            dropSelf(CosmosBlocks.RUBITITE.get());
            dropSelf(CosmosBlocks.REDROCK.get());
            dropSelf(CosmosBlocks.BLOODSLATE.get());
            dropSelf(CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE.get());

            dropSelf(CosmosBlocks.FERRIC_STONE.get());
            dropSelf(CosmosBlocks.FERRIC_HUSK.get());

            dropSelf(CosmosBlocks.HEMATITE.get());
            dropSelf(CosmosBlocks.WEATHERED_HEMATITE.get());
            dropSelf(CosmosBlocks.OXIDIZED_HEMATITE.get());

            dropSelf(CosmosBlocks.SLAGSLATE.get());
            dropSelf(CosmosBlocks.SLAGSLATE_BRICKS.get());
            dropSelf(CosmosBlocks.SLAGSLATE_TILES.get());
            dropSelf(CosmosBlocks.FLAKING_SLAGSLATE.get());
            dropSelf(CosmosBlocks.FROSTED_SLAGSLATE.get());
            dropSelf(CosmosBlocks.JAGGED_SLAGSLATE.get());

            oreDrop(CosmosBlocks.SLAGSLATE_IRON_ORE.get(), Items.RAW_IRON);
            oreDrop(CosmosBlocks.SLAGSLATE_TITANIUM_ORE.get(), CosmosItems.RAW_TITANIUM.get());
            oreDrop(CosmosBlocks.SLAGSLATE_NICKEL_ORE.get(), CosmosItems.RAW_NICKEL.get());

            dropSelf(CosmosBlocks.UMBER_BASALT.get());
            dropSelf(CosmosBlocks.UMBER_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.UMBER_BASALT_PILLAR.get());

            oreDrop(CosmosBlocks.UMBER_IRON_ORE.get(), Items.RAW_IRON);
            oreDrop(CosmosBlocks.UMBER_TITANIUM_ORE.get(), CosmosItems.RAW_TITANIUM.get());
            oreDrop(CosmosBlocks.UMBER_NICKEL_ORE.get(), CosmosItems.RAW_NICKEL.get());

            dropSelf(CosmosBlocks.MARTIAN_SCULPTURE.get());

            // venusian
            dropSelf(CosmosBlocks.PYROCLASTIC_STONE.get());
            dropSelf(CosmosBlocks.SCORCHED_STONE.get());
            dropSelf(CosmosBlocks.SEARED_STONE.get());

            dropSelf(CosmosBlocks.ASHSTONE.get());
            dropSelf(CosmosBlocks.ASH_BASALT.get());
            dropSelf(CosmosBlocks.POLISHED_ASHSTONE.get());
            dropSelf(CosmosBlocks.CHISELED_ASHSTONE.get());
            dropSelf(CosmosBlocks.ASHSTONE_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_ASHSTONE_BRICKS.get());
            dropSelf(CosmosBlocks.ASHSTONE_PILLAR.get());

            dropSelf(CosmosBlocks.BLISTERSTONE.get());
            dropSelf(CosmosBlocks.POLISHED_BLISTERSTONE.get());
            dropSelf(CosmosBlocks.CHISELED_BLISTERSTONE.get());
            dropSelf(CosmosBlocks.BLISTERSTONE_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS.get());
            dropSelf(CosmosBlocks.BLISTERSTONE_PILLAR.get());

            dropSelf(CosmosBlocks.VENUSIAN_BASALT.get());
            dropSelf(CosmosBlocks.POLISHED_VENUSIAN_BASALT.get());
            dropSelf(CosmosBlocks.CHISELED_VENUSIAN_BASALT.get());
            dropSelf(CosmosBlocks.VENUSIAN_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.VENUSIAN_BASALT_PILLAR.get());

            // mercurian
            dropSelf(CosmosBlocks.SCORCHED_DUST.get());
            dropSelf(CosmosBlocks.IRON_SLITSTONE.get());
            dropSelf(CosmosBlocks.IRON_VEINSTONE.get());

            dropSelf(CosmosBlocks.MERCURIAN_BASALT.get());
            dropSelf(CosmosBlocks.POLISHED_MERCURIAN_BASALT.get());
            dropSelf(CosmosBlocks.CHISELED_MERCURIAN_BASALT.get());
            dropSelf(CosmosBlocks.MERCURIAN_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.MERCURIAN_BASALT_PILLAR.get());

            dropSelf(CosmosBlocks.MERCURIAN_REGOLITH.get());
            dropSelf(CosmosBlocks.POLISHED_MERCURIAN_REGOLITH.get());
            dropSelf(CosmosBlocks.CHISELED_MERCURIAN_REGOLITH.get());
            dropSelf(CosmosBlocks.MERCURIAN_REGOLITH_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS.get());
            dropSelf(CosmosBlocks.MERCURIAN_REGOLITH_PILLAR.get());

            dropSelf(CosmosBlocks.MERCURIAN_STONE.get());
            dropSelf(CosmosBlocks.POLISHED_MERCURIAN_STONE.get());
            dropSelf(CosmosBlocks.CHISELED_MERCURIAN_STONE.get());
            dropSelf(CosmosBlocks.MERCURIAN_STONE_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS.get());
            dropSelf(CosmosBlocks.MERCURIAN_STONE_PILLAR.get());

            // titan
            dropSelf(CosmosBlocks.VOLCANIC_SAND.get());

            dropSelf(CosmosBlocks.FRACTURED_BASALT.get());
            dropSelf(CosmosBlocks.POLISHED_FRACTURED_BASALT.get());
            dropSelf(CosmosBlocks.CHISELED_FRACTURED_BASALT.get());
            dropSelf(CosmosBlocks.FRACTURED_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.SHATTERED_BASALT_BRICKS.get());
            dropSelf(CosmosBlocks.FRACTURED_BASALT_PILLAR.get());
            dropSelf(CosmosBlocks.FRACTURED_BASALT_TILES.get());
            dropSelf(CosmosBlocks.SHATTERED_BASALT_TILES.get());

            dropSelf(CosmosBlocks.VOLCANIC_SANDSTONE.get());
            dropSelf(CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE.get());
            dropSelf(CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE.get());
            dropSelf(CosmosBlocks.CUT_VOLCANIC_SANDSTONE.get());

            // pluto
            dropSelf(CosmosBlocks.RED_SNOW.get());
            dropSelf(CosmosBlocks.PACKED_RED_SNOW.get());

            // europa
            dropSelf(CosmosBlocks.BRASH_ICE.get());
            dropSelf(CosmosBlocks.POLISHED_BRASH_ICE.get());
            dropSelf(CosmosBlocks.CHISELED_BRASH_ICE.get());
            dropSelf(CosmosBlocks.BRASH_ICE_BRICKS.get());
            dropSelf(CosmosBlocks.CRACKED_BRASH_ICE.get());
            dropSelf(CosmosBlocks.CRACKED_BRASH_ICE_BRICKS.get());
            dropSelf(CosmosBlocks.BRASH_ICE_PILLAR.get());

            dropSelf(CosmosBlocks.SOFT_ICE.get());
            dropSelf(CosmosBlocks.SOFT_ICE_BRICKS.get());
            dropSelf(CosmosBlocks.DENSE_ICE.get());
            dropSelf(CosmosBlocks.SLEET_ICE.get());

            // material
            dropSelf(CosmosBlocks.STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.CUT_STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.FOLDED_STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.GROOVED_STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.PITTED_STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.RIVETED_STEEL_BLOCK.get());
            dropSelf(CosmosBlocks.STEEL_SCAFFOLDING.get());

            // silk touch only
            silkOnly(CosmosBlocks.BLASTPROOF_GLASS.get());

            dropSelf(CosmosBlocks.RAW_NICKEL_BLOCK.get());
            dropSelf(CosmosBlocks.NICKEL_BLOCK.get());
            dropSelf(CosmosBlocks.POLISHED_NICKEL.get());
            dropSelf(CosmosBlocks.NICKEL_PLATING.get());
            dropSelf(CosmosBlocks.NICKEL_TILES.get());
            dropSelf(CosmosBlocks.CHISELED_NICKEL.get());
            dropSelf(CosmosBlocks.NICKEL_SHIELDING.get());

            dropSelf(CosmosBlocks.CHARGED_QUARTZ_BASE.get());
            multiDrop(CosmosBlocks.CHARGED_QUARTZ.get(), CosmosItems.CHARGED_QUARTZ.get(), 1, 4);
            dropSelf(CosmosBlocks.PURE_CHARGED_QUARTZ_BASE.get());
            multiDrop(CosmosBlocks.PURE_CHARGED_QUARTZ.get(), CosmosItems.CHARGED_QUARTZ.get(), 2, 8);

            dropSelf(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT_BASE.get());
            multiDrop(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT.get(), CosmosItems.CHARGED_QUARTZ.get(), 0, 1);
            dropSelf(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT_BASE.get());
            multiDrop(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT.get(), CosmosItems.CHARGED_QUARTZ.get(), 0, 2);

            dropSelf(CosmosBlocks.FLAG.get());
            add(CosmosBlocks.FLAG_TOP.get(), noDrop());

            dropSelf(CosmosBlocks.GRAPHITE_BLOCK.get());
            dropSelf(CosmosBlocks.CARBON_BLOCK.get());
            // iron nuggets, silk touch gives the block
            multiDrop(CosmosBlocks.IRON_RICH_DEEPSLATE.get(), Items.IRON_NUGGET, 10, 13);
        }

        private void oreDrop(Block block, Item item) {
            add(block, createOreDrop(block, item));
        }

        private void multiDrop(Block block, Item item, float min, float max) {
            add(block, createSilkTouchDispatchTable(block,
                    applyExplosionDecay(block,
                            LootItem.lootTableItem(item)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max))))));
        }

        private void silkOnly(Block block) {
            add(block, createSilkTouchOnlyTable(block));
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return CosmosBlocks.BLOCKS.getEntries().stream().map(RegistryObject::get)::iterator;
        }
    }
}