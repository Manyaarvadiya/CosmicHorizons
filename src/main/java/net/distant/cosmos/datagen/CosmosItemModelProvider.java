package net.distant.cosmos.datagen;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.distant.cosmos.core.registry.CosmosItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class CosmosItemModelProvider extends ItemModelProvider {

    public CosmosItemModelProvider(PackOutput output, ExistingFileHelper fileHelper) {
        super(output, CosmosMod.MODID, fileHelper);
    }

    @Override
    protected void registerModels() {
        // campfire
        simpleItem(CosmosItems.ROASTING_STICK);
        simpleItem(CosmosItems.MARSHMALLOW);

        // materials
        simpleItem(CosmosItems.STEEL_INGOT);

        simpleItem(CosmosItems.RAW_TITANIUM);
        simpleItem(CosmosItems.TITANIUM_INGOT);

        simpleItem(CosmosItems.RAW_NICKEL);
        simpleItem(CosmosItems.NICKEL_INGOT);

        simpleItem(CosmosItems.CHARGED_QUARTZ);

        // space suit
        simpleItem(CosmosItems.SPACE_SUIT_HELMET);
        simpleItem(CosmosItems.SPACE_SUIT_CHESTPLATE);
        simpleItem(CosmosItems.SPACE_SUIT_LEGGINGS);
        simpleItem(CosmosItems.SPACE_SUIT_BOOTS);

        // lunar
        blockItem(CosmosBlocks.LUNAR_DUST);
        blockItem(CosmosBlocks.LUNAR_COBBLESTONE);
        blockItem(CosmosBlocks.ANORTHITE);
        blockItem(CosmosBlocks.LUNAR_RUBBLE);
        blockItem(CosmosBlocks.CRUSHED_BASALT);

        blockItem(CosmosBlocks.LUNAR_IRON_ORE);
        blockItem(CosmosBlocks.BASALT_IRON_ORE);
        blockItem(CosmosBlocks.LUNAR_GOLD_ORE);
        blockItem(CosmosBlocks.BASALT_GOLD_ORE);
        blockItem(CosmosBlocks.BASALT_TITANIUM_ORE);

        blockItem(CosmosBlocks.BRECCIA);
        blockItem(CosmosBlocks.POLISHED_BRECCIA);
        blockItem(CosmosBlocks.CHISELED_BRECCIA);
        blockItem(CosmosBlocks.BRECCIA_BRICKS);
        blockItem(CosmosBlocks.CRACKED_BRECCIA_BRICKS);
        blockItem(CosmosBlocks.BRECCIA_PILLAR);

        blockItem(CosmosBlocks.LUNAR_REGOLITH);
        blockItem(CosmosBlocks.POLISHED_LUNAR_REGOLITH);
        blockItem(CosmosBlocks.CHISELED_LUNAR_REGOLITH);
        blockItem(CosmosBlocks.LUNAR_REGOLITH_BRICKS);
        blockItem(CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS);
        blockItem(CosmosBlocks.LUNAR_REGOLITH_PILLAR);

        blockItem(CosmosBlocks.LUNAR_STONE);
        blockItem(CosmosBlocks.PACKED_LUNAR_STONE);
        blockItem(CosmosBlocks.POLISHED_LUNAR_STONE);
        blockItem(CosmosBlocks.CHISELED_LUNAR_STONE);
        blockItem(CosmosBlocks.LUNAR_STONE_BRICKS);
        blockItem(CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS);
        blockItem(CosmosBlocks.LUNAR_STONE_PILLAR);

        //martian
        blockItem(CosmosBlocks.DRY_ICE);
        blockItem(CosmosBlocks.MARTIAN_DUST);
        blockItem(CosmosBlocks.MARTIAN_CLAY);
        withExistingParent("martian_dust_layers", new ResourceLocation(CosmosMod.MODID, "block/martian_dust_layers_height2"));

        blockItem(CosmosBlocks.MARTIAN_STONE);
        blockItem(CosmosBlocks.MARTIAN_COBBLESTONE);
        blockItem(CosmosBlocks.OCHRE_REGOLITH);

        blockItem(CosmosBlocks.RUSTED_TUFF);
        blockItem(CosmosBlocks.RUST_SHALE);
        blockItem(CosmosBlocks.MARTIAN_SCORIA);
        blockItem(CosmosBlocks.MARTIAN_GABBRO);

        blockItem(CosmosBlocks.REDSTONE_POWDER);
        blockItem(CosmosBlocks.RUBITITE);
        blockItem(CosmosBlocks.REDROCK);
        blockItem(CosmosBlocks.BLOODSLATE);
        blockItem(CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE);

        blockItem(CosmosBlocks.FERRIC_STONE);
        blockItem(CosmosBlocks.FERRIC_HUSK);

        blockItem(CosmosBlocks.HEMATITE);
        blockItem(CosmosBlocks.WEATHERED_HEMATITE);
        blockItem(CosmosBlocks.OXIDIZED_HEMATITE);

        blockItem(CosmosBlocks.SLAGSLATE);
        blockItem(CosmosBlocks.SLAGSLATE_BRICKS);
        blockItem(CosmosBlocks.SLAGSLATE_TILES);
        blockItem(CosmosBlocks.FLAKING_SLAGSLATE);
        blockItem(CosmosBlocks.FROSTED_SLAGSLATE);

        blockItem(CosmosBlocks.SLAGSLATE_IRON_ORE);
        blockItem(CosmosBlocks.SLAGSLATE_TITANIUM_ORE);
        blockItem(CosmosBlocks.SLAGSLATE_NICKEL_ORE);

        blockItem(CosmosBlocks.UMBER_BASALT);
        blockItem(CosmosBlocks.UMBER_BASALT_BRICKS);
        blockItem(CosmosBlocks.UMBER_BASALT_PILLAR);

        blockItem(CosmosBlocks.UMBER_IRON_ORE);
        blockItem(CosmosBlocks.UMBER_TITANIUM_ORE);
        blockItem(CosmosBlocks.UMBER_NICKEL_ORE);

        blockItem(CosmosBlocks.MARTIAN_SCULPTURE);

        // venusian
        blockItem(CosmosBlocks.PYROCLASTIC_STONE);
        blockItem(CosmosBlocks.SCORCHED_STONE);
        blockItem(CosmosBlocks.SEARED_STONE);

        blockItem(CosmosBlocks.ASHSTONE);
        blockItem(CosmosBlocks.ASH_BASALT);
        blockItem(CosmosBlocks.POLISHED_ASHSTONE);
        blockItem(CosmosBlocks.CHISELED_ASHSTONE);
        blockItem(CosmosBlocks.ASHSTONE_BRICKS);
        blockItem(CosmosBlocks.CRACKED_ASHSTONE_BRICKS);
        blockItem(CosmosBlocks.ASHSTONE_PILLAR);

        blockItem(CosmosBlocks.BLISTERSTONE);
        blockItem(CosmosBlocks.POLISHED_BLISTERSTONE);
        blockItem(CosmosBlocks.CHISELED_BLISTERSTONE);
        blockItem(CosmosBlocks.BLISTERSTONE_BRICKS);
        blockItem(CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS);
        blockItem(CosmosBlocks.BLISTERSTONE_PILLAR);

        blockItem(CosmosBlocks.VENUSIAN_BASALT);
        blockItem(CosmosBlocks.POLISHED_VENUSIAN_BASALT);
        blockItem(CosmosBlocks.CHISELED_VENUSIAN_BASALT);
        blockItem(CosmosBlocks.VENUSIAN_BASALT_BRICKS);
        blockItem(CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS);
        blockItem(CosmosBlocks.VENUSIAN_BASALT_PILLAR);

        // mercurian
        blockItem(CosmosBlocks.SCORCHED_DUST);
        blockItem(CosmosBlocks.IRON_SLITSTONE);
        blockItem(CosmosBlocks.IRON_VEINSTONE);

        blockItem(CosmosBlocks.MERCURIAN_BASALT);
        blockItem(CosmosBlocks.POLISHED_MERCURIAN_BASALT);
        blockItem(CosmosBlocks.CHISELED_MERCURIAN_BASALT);
        blockItem(CosmosBlocks.MERCURIAN_BASALT_BRICKS);
        blockItem(CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS);
        blockItem(CosmosBlocks.MERCURIAN_BASALT_PILLAR);

        blockItem(CosmosBlocks.MERCURIAN_REGOLITH);
        blockItem(CosmosBlocks.POLISHED_MERCURIAN_REGOLITH);
        blockItem(CosmosBlocks.CHISELED_MERCURIAN_REGOLITH);
        blockItem(CosmosBlocks.MERCURIAN_REGOLITH_BRICKS);
        blockItem(CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS);
        blockItem(CosmosBlocks.MERCURIAN_REGOLITH_PILLAR);

        blockItem(CosmosBlocks.MERCURIAN_STONE);
        blockItem(CosmosBlocks.POLISHED_MERCURIAN_STONE);
        blockItem(CosmosBlocks.CHISELED_MERCURIAN_STONE);
        blockItem(CosmosBlocks.MERCURIAN_STONE_BRICKS);
        blockItem(CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS);
        blockItem(CosmosBlocks.MERCURIAN_STONE_PILLAR);

        // titan
        blockItem(CosmosBlocks.VOLCANIC_SAND);

        blockItem(CosmosBlocks.FRACTURED_BASALT);
        blockItem(CosmosBlocks.POLISHED_FRACTURED_BASALT);
        blockItem(CosmosBlocks.CHISELED_FRACTURED_BASALT);
        blockItem(CosmosBlocks.FRACTURED_BASALT_BRICKS);
        blockItem(CosmosBlocks.SHATTERED_BASALT_BRICKS);
        blockItem(CosmosBlocks.FRACTURED_BASALT_PILLAR);
        blockItem(CosmosBlocks.FRACTURED_BASALT_TILES);
        blockItem(CosmosBlocks.SHATTERED_BASALT_TILES);

        blockItem(CosmosBlocks.VOLCANIC_SANDSTONE);
        blockItem(CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE);
        blockItem(CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE);
        blockItem(CosmosBlocks.CUT_VOLCANIC_SANDSTONE);

        // pluto
        blockItem(CosmosBlocks.RED_SNOW);
        blockItem(CosmosBlocks.PACKED_RED_SNOW);

        // europa
        blockItem(CosmosBlocks.BRASH_ICE);
        blockItem(CosmosBlocks.POLISHED_BRASH_ICE);
        blockItem(CosmosBlocks.CHISELED_BRASH_ICE);
        blockItem(CosmosBlocks.BRASH_ICE_BRICKS);
        blockItem(CosmosBlocks.CRACKED_BRASH_ICE);
        blockItem(CosmosBlocks.CRACKED_BRASH_ICE_BRICKS);
        blockItem(CosmosBlocks.BRASH_ICE_PILLAR);

        blockItem(CosmosBlocks.SOFT_ICE);
        blockItem(CosmosBlocks.SOFT_ICE_BRICKS);
        blockItem(CosmosBlocks.DENSE_ICE);
        blockItem(CosmosBlocks.SLEET_ICE);

        // material
        blockItem(CosmosBlocks.STEEL_BLOCK);
        blockItem(CosmosBlocks.CUT_STEEL_BLOCK);
        blockItem(CosmosBlocks.FOLDED_STEEL_BLOCK);
        blockItem(CosmosBlocks.GROOVED_STEEL_BLOCK);
        blockItem(CosmosBlocks.PITTED_STEEL_BLOCK);
        blockItem(CosmosBlocks.RIVETED_STEEL_BLOCK);
        blockItem(CosmosBlocks.STEEL_SCAFFOLDING);

        blockItem(CosmosBlocks.BLASTPROOF_GLASS);

        blockItem(CosmosBlocks.RAW_NICKEL_BLOCK);
        blockItem(CosmosBlocks.NICKEL_BLOCK);
        blockItem(CosmosBlocks.POLISHED_NICKEL);
        blockItem(CosmosBlocks.NICKEL_PLATING);
        blockItem(CosmosBlocks.NICKEL_TILES);
        blockItem(CosmosBlocks.CHISELED_NICKEL);
        blockItem(CosmosBlocks.NICKEL_SHIELDING);

        blockItem(CosmosBlocks.CHARGED_QUARTZ_BASE);
        blockItem(CosmosBlocks.CHARGED_QUARTZ);
        blockItem(CosmosBlocks.PURE_CHARGED_QUARTZ_BASE);
        blockItem(CosmosBlocks.PURE_CHARGED_QUARTZ);

        fragmentBlockItem(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT_BASE);
        fragmentBlockItem(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT);
        fragmentBlockItem(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT_BASE);
        fragmentBlockItem(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT);

        blockItem(CosmosBlocks.GRAPHITE_BLOCK);
        blockItem(CosmosBlocks.CARBON_BLOCK);
        blockItem(CosmosBlocks.IRON_RICH_DEEPSLATE);
    }

    private ItemModelBuilder simpleItem(RegistryObject<Item> item) {
        String name = item.getId().getPath();
        return withExistingParent(name, new ResourceLocation("item/generated"))
                .texture("layer0", new ResourceLocation(CosmosMod.MODID, "item/" + name));
    }

    private void blockItem(RegistryObject<? extends Block> block) {
        String name = ForgeRegistries.BLOCKS.getKey(block.get()).getPath();
        withExistingParent(name, new ResourceLocation(CosmosMod.MODID, "block/" + name));
    }

    private void fragmentBlockItem(RegistryObject<? extends Block> block) {
        String name = ForgeRegistries.BLOCKS.getKey(block.get()).getPath();
        withExistingParent(name, new ResourceLocation(CosmosMod.MODID, "block/" + name + "_center"));
    }
}