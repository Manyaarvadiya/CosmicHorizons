package net.distant.cosmos.datagen;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.block.base.CosmosSpikeBlock;
import net.distant.cosmos.core.block.base.CosmosTerracottaBlock;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// reaaranged some bullsit here
public class CosmosBlockStateProvider extends BlockStateProvider {

    public CosmosBlockStateProvider(PackOutput output, ExistingFileHelper fileHelper) {
        super(output, CosmosMod.MODID, fileHelper);
    }
    @Override
    protected void registerStatesAndModels() {
        // lunar
        solidBlock(CosmosBlocks.LUNAR_DUST);
        solidBlock(CosmosBlocks.LUNAR_COBBLESTONE);
        solidBlock(CosmosBlocks.ANORTHITE);
        solidBlock(CosmosBlocks.LUNAR_RUBBLE);
        solidBlock(CosmosBlocks.CRUSHED_BASALT);
        spikeBlock(CosmosBlocks.BASALT_SPIKE);

        solidBlock(CosmosBlocks.LUNAR_IRON_ORE);
        solidBlock(CosmosBlocks.BASALT_IRON_ORE);
        solidBlock(CosmosBlocks.LUNAR_GOLD_ORE);
        solidBlock(CosmosBlocks.BASALT_GOLD_ORE);
        solidBlock(CosmosBlocks.BASALT_TITANIUM_ORE);

        solidBlock(CosmosBlocks.BRECCIA);
        solidBlock(CosmosBlocks.POLISHED_BRECCIA);
        terracottaBlock(CosmosBlocks.CHISELED_BRECCIA);
        solidBlock(CosmosBlocks.BRECCIA_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_BRECCIA_BRICKS);
        pillarBlock(CosmosBlocks.BRECCIA_PILLAR);

        solidBlock(CosmosBlocks.LUNAR_REGOLITH);
        solidBlock(CosmosBlocks.POLISHED_LUNAR_REGOLITH);
        solidBlock(CosmosBlocks.CHISELED_LUNAR_REGOLITH);
        solidBlock(CosmosBlocks.LUNAR_REGOLITH_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS);
        pillarBlock(CosmosBlocks.LUNAR_REGOLITH_PILLAR);

        solidBlock(CosmosBlocks.LUNAR_STONE);
        solidBlock(CosmosBlocks.PACKED_LUNAR_STONE);
        solidBlock(CosmosBlocks.POLISHED_LUNAR_STONE);
        solidBlock(CosmosBlocks.CHISELED_LUNAR_STONE);
        solidBlock(CosmosBlocks.LUNAR_STONE_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS);
        pillarBlock(CosmosBlocks.LUNAR_STONE_PILLAR);

        // martian
        solidBlock(CosmosBlocks.DRY_ICE);
        solidBlock(CosmosBlocks.MARTIAN_DUST);
        solidBlock(CosmosBlocks.MARTIAN_CLAY);
        layeredBlock(CosmosBlocks.MARTIAN_DUST_LAYERS);

        solidBlock(CosmosBlocks.MARTIAN_STONE);
        solidBlock(CosmosBlocks.MARTIAN_COBBLESTONE);
        solidBlock(CosmosBlocks.OCHRE_REGOLITH);

        solidBlock(CosmosBlocks.RUSTED_TUFF);
        solidBlock(CosmosBlocks.RUST_SHALE);
        solidBlock(CosmosBlocks.MARTIAN_SCORIA);
        solidBlock(CosmosBlocks.MARTIAN_GABBRO);

        solidBlock(CosmosBlocks.REDSTONE_POWDER);
        solidBlock(CosmosBlocks.RUBITITE);
        solidBlock(CosmosBlocks.REDROCK);
        solidBlock(CosmosBlocks.BLOODSLATE);
        solidBlock(CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE);

        solidBlock(CosmosBlocks.FERRIC_STONE);
        solidBlock(CosmosBlocks.FERRIC_HUSK);

        solidBlock(CosmosBlocks.HEMATITE);
        solidBlock(CosmosBlocks.WEATHERED_HEMATITE);
        solidBlock(CosmosBlocks.OXIDIZED_HEMATITE);

        solidBlock(CosmosBlocks.SLAGSLATE);
        solidBlock(CosmosBlocks.SLAGSLATE_BRICKS);
        solidBlock(CosmosBlocks.SLAGSLATE_TILES);
        solidBlock(CosmosBlocks.FLAKING_SLAGSLATE);
        solidBlock(CosmosBlocks.FROSTED_SLAGSLATE);

        solidBlock(CosmosBlocks.SLAGSLATE_IRON_ORE);
        solidBlock(CosmosBlocks.SLAGSLATE_TITANIUM_ORE);
        solidBlock(CosmosBlocks.SLAGSLATE_NICKEL_ORE);

        solidBlock(CosmosBlocks.UMBER_BASALT);
        solidBlock(CosmosBlocks.UMBER_BASALT_BRICKS);
        pillarBlock(CosmosBlocks.UMBER_BASALT_PILLAR);

        solidBlock(CosmosBlocks.UMBER_IRON_ORE);
        solidBlock(CosmosBlocks.UMBER_TITANIUM_ORE);
        solidBlock(CosmosBlocks.UMBER_NICKEL_ORE);

        // venusian
        solidBlock(CosmosBlocks.PYROCLASTIC_STONE);
        solidBlock(CosmosBlocks.SCORCHED_STONE);
        solidBlock(CosmosBlocks.SEARED_STONE);

        solidBlock(CosmosBlocks.ASHSTONE);
        solidBlock(CosmosBlocks.ASH_BASALT);
        solidBlock(CosmosBlocks.POLISHED_ASHSTONE);
        solidBlock(CosmosBlocks.CHISELED_ASHSTONE);
        solidBlock(CosmosBlocks.ASHSTONE_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_ASHSTONE_BRICKS);
        pillarBlock(CosmosBlocks.ASHSTONE_PILLAR);

        solidBlock(CosmosBlocks.BLISTERSTONE);
        solidBlock(CosmosBlocks.POLISHED_BLISTERSTONE);
        pillarBlock(CosmosBlocks.CHISELED_BLISTERSTONE); // has axis
        solidBlock(CosmosBlocks.BLISTERSTONE_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS);
        pillarBlock(CosmosBlocks.BLISTERSTONE_PILLAR);

        solidBlock(CosmosBlocks.VENUSIAN_BASALT);
        solidBlock(CosmosBlocks.POLISHED_VENUSIAN_BASALT);
        solidBlock(CosmosBlocks.CHISELED_VENUSIAN_BASALT);
        solidBlock(CosmosBlocks.VENUSIAN_BASALT_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS);
        pillarBlock(CosmosBlocks.VENUSIAN_BASALT_PILLAR);

        // mercurian
        solidBlock(CosmosBlocks.SCORCHED_DUST);
        solidBlock(CosmosBlocks.IRON_SLITSTONE);
        solidBlock(CosmosBlocks.IRON_VEINSTONE);

        solidBlock(CosmosBlocks.MERCURIAN_BASALT);
        solidBlock(CosmosBlocks.POLISHED_MERCURIAN_BASALT);
        solidBlock(CosmosBlocks.CHISELED_MERCURIAN_BASALT);
        solidBlock(CosmosBlocks.MERCURIAN_BASALT_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS);
        pillarBlock(CosmosBlocks.MERCURIAN_BASALT_PILLAR);

        solidBlock(CosmosBlocks.MERCURIAN_REGOLITH);
        solidBlock(CosmosBlocks.POLISHED_MERCURIAN_REGOLITH);
        solidBlock(CosmosBlocks.CHISELED_MERCURIAN_REGOLITH);
        solidBlock(CosmosBlocks.MERCURIAN_REGOLITH_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS);
        pillarBlock(CosmosBlocks.MERCURIAN_REGOLITH_PILLAR);

        solidBlock(CosmosBlocks.MERCURIAN_STONE);
        solidBlock(CosmosBlocks.POLISHED_MERCURIAN_STONE);
        solidBlock(CosmosBlocks.CHISELED_MERCURIAN_STONE);
        solidBlock(CosmosBlocks.MERCURIAN_STONE_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS);
        pillarBlock(CosmosBlocks.MERCURIAN_STONE_PILLAR);

        // titan
        solidBlock(CosmosBlocks.VOLCANIC_SAND);

        solidBlock(CosmosBlocks.FRACTURED_BASALT);
        solidBlock(CosmosBlocks.POLISHED_FRACTURED_BASALT);
        solidBlock(CosmosBlocks.CHISELED_FRACTURED_BASALT);
        solidBlock(CosmosBlocks.FRACTURED_BASALT_BRICKS);
        solidBlock(CosmosBlocks.SHATTERED_BASALT_BRICKS);
        pillarBlock(CosmosBlocks.FRACTURED_BASALT_PILLAR);
        solidBlock(CosmosBlocks.FRACTURED_BASALT_TILES);
        solidBlock(CosmosBlocks.SHATTERED_BASALT_TILES);

        solidBlock(CosmosBlocks.VOLCANIC_SANDSTONE);
        solidBlock(CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE);
        solidBlock(CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE);
        solidBlock(CosmosBlocks.CUT_VOLCANIC_SANDSTONE);

        // pluto
        solidBlock(CosmosBlocks.RED_SNOW);
        solidBlock(CosmosBlocks.PACKED_RED_SNOW);

        // europa
        solidBlock(CosmosBlocks.BRASH_ICE);
        solidBlock(CosmosBlocks.POLISHED_BRASH_ICE);
        solidBlock(CosmosBlocks.CHISELED_BRASH_ICE);
        solidBlock(CosmosBlocks.BRASH_ICE_BRICKS);
        solidBlock(CosmosBlocks.CRACKED_BRASH_ICE);
        solidBlock(CosmosBlocks.CRACKED_BRASH_ICE_BRICKS);
        pillarBlock(CosmosBlocks.BRASH_ICE_PILLAR);

        solidBlock(CosmosBlocks.SOFT_ICE);
        solidBlock(CosmosBlocks.SOFT_ICE_BRICKS);
        solidBlock(CosmosBlocks.DENSE_ICE);
        solidBlock(CosmosBlocks.SLEET_ICE);

        // material
        solidBlock(CosmosBlocks.STEEL_BLOCK);
        solidBlock(CosmosBlocks.CUT_STEEL_BLOCK);
        steelSidedAxisBlock(CosmosBlocks.FOLDED_STEEL_BLOCK);
        steelSidedAxisBlock(CosmosBlocks.GROOVED_STEEL_BLOCK);
        solidBlock(CosmosBlocks.PITTED_STEEL_BLOCK);
        solidBlock(CosmosBlocks.RIVETED_STEEL_BLOCK);
        cutoutBlock(CosmosBlocks.STEEL_SCAFFOLDING);

        glassBlock(CosmosBlocks.BLASTPROOF_GLASS);

        solidBlock(CosmosBlocks.RAW_NICKEL_BLOCK);
        solidBlock(CosmosBlocks.NICKEL_BLOCK);
        solidBlock(CosmosBlocks.POLISHED_NICKEL);
        solidBlock(CosmosBlocks.NICKEL_PLATING);
        solidBlock(CosmosBlocks.NICKEL_TILES);
        solidBlock(CosmosBlocks.CHISELED_NICKEL);
        solidBlock(CosmosBlocks.NICKEL_SHIELDING);

        allAroundBlock(CosmosBlocks.CHARGED_QUARTZ_BASE);
        solidBlock(CosmosBlocks.CHARGED_QUARTZ);
        allAroundTranslucentBlock(CosmosBlocks.PURE_CHARGED_QUARTZ_BASE);
        translucentBlock(CosmosBlocks.PURE_CHARGED_QUARTZ);

        fixedPillarBlock(CosmosBlocks.GRAPHITE_BLOCK);
        fixedPillarBlock(CosmosBlocks.CARBON_BLOCK);
        solidBlock(CosmosBlocks.IRON_RICH_DEEPSLATE);
    }

    // cube_all
    private void cubeBlock(RegistryObject<Block> block, String renderType) {
        Block b = block.get();
        String name = name(b);
        simpleBlock(b, models().cubeAll(name, modLoc("block/" + name)).renderType(renderType));
    }

    private void solidBlock(RegistryObject<Block> block) {
        cubeBlock(block, "solid");
    }

    private void cutoutBlock(RegistryObject<Block> block) {
        cubeBlock(block, "cutout");
    }

    private void translucentBlock(RegistryObject<Block> block) {
        cubeBlock(block, "translucent");
    }

    // vanilla glass model with the block texture
    private void glassBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);
        ModelFile model = models()
                .withExistingParent(name, new ResourceLocation("minecraft", "block/glass"))
                .texture("all", modLoc("block/" + name))
                .texture("particle", modLoc("block/" + name))
                .renderType("cutout");
        simpleBlock(b, model);
    }

    // glazed terracotta style, rotates with facing when the block has it
    private void terracottaBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);
        ResourceLocation tex = modLoc("block/" + name);

        ModelFile model = models()
                .withExistingParent(name, "minecraft:block/template_glazed_terracotta")
                .texture("pattern", tex)
                .texture("particle", tex)
                .renderType("solid");

        if (b.getStateDefinition().getProperties().contains(CosmosTerracottaBlock.FACING)) {
            getVariantBuilder(b).forAllStates(state -> {
                int rot = switch (state.getValue(CosmosTerracottaBlock.FACING)) {
                    case WEST -> 90;
                    case NORTH -> 180;
                    case EAST -> 270;
                    default -> 0;
                };
                return ConfiguredModel.builder().modelFile(model).rotationY(rot).build();
            });
        } else {
            simpleBlock(b, model);
        }
    }

    // _side and _top textures, rotates with axis
    private void pillarBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);
        ResourceLocation side = modLoc("block/" + name + "_side");
        ResourceLocation top = modLoc("block/" + name + "_top");
        axisBlock(b, cubeModel(name, top, top, side, top, "solid"));
    }

    // own texture on the sides, steel_block on the ends, rotates with axis
    private void steelSidedAxisBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);
        ResourceLocation side = modLoc("block/" + name);
        ResourceLocation steel = modLoc("block/steel_block");
        axisBlock(b, cubeModel(name, steel, steel, side, steel, "solid"));
    }

    // _side and _top textures, no rotation
    private void fixedPillarBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);
        ResourceLocation side = modLoc("block/" + name + "_side");
        ResourceLocation top = modLoc("block/" + name + "_top");
        simpleBlock(b, cubeModel(name, top, top, side, top, "solid"));
    }

    // _side, _top and _bottom textures
    private void allAroundBlock(RegistryObject<Block> block) {
        allAround(block, "solid");
    }

    private void allAroundTranslucentBlock(RegistryObject<Block> block) {
        allAround(block, "translucent");
    }

    private void allAround(RegistryObject<Block> block, String renderType) {
        Block b = block.get();
        String name = name(b);
        ResourceLocation side = modLoc("block/" + name + "_side");
        ResourceLocation top = modLoc("block/" + name + "_top");
        ResourceLocation bottom = modLoc("block/" + name + "_bottom");
        simpleBlock(b, cubeModel(name, bottom, top, side, top, renderType));
    }

    // all 8 snow layer heights using vanilla snow_height parents
    private void layeredBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);

        // martian_dust_layers uses the martian_dust texture
        String textureName = name.endsWith("_layers")
                ? name.substring(0, name.length() - "_layers".length())
                : name;
        ResourceLocation tex = modLoc("block/" + textureName);

        getVariantBuilder(b).forAllStatesExcept(state -> {
            int layers = state.getValue(SnowLayerBlock.LAYERS);

            ModelFile model;
            if (layers < 8) {
                model = models()
                        .withExistingParent(name + "_height" + (layers * 2),
                                new ResourceLocation("minecraft", "block/snow_height" + (layers * 2)))
                        .texture("particle", tex)
                        .texture("texture", tex);
            } else {
                model = models()
                        .withExistingParent(name + "_height16",
                                new ResourceLocation("minecraft", "block/cube"))
                        .texture("particle", tex)
                        .texture("up", tex)
                        .texture("down", tex)
                        .texture("north", tex)
                        .texture("east", tex)
                        .texture("south", tex)
                        .texture("west", tex);
            }

            return ConfiguredModel.builder().modelFile(model).build();
        });
    }

    // one cross model per facing and part
    private void spikeBlock(RegistryObject<Block> block) {
        Block b = block.get();
        String name = name(b);

        ModelFile upSingle = crossModel(name + "_up_single", name + "_up");
        ModelFile upLower = crossModel(name + "_up_lower_model", name + "_up_lower");
        ModelFile upUpper = crossModel(name + "_up_upper_model", name + "_up_upper");
        ModelFile downSingle = crossModel(name + "_down_single", name + "_down");
        ModelFile downUpper = crossModel(name + "_down_upper_model", name + "_down_upper");
        ModelFile downLower = crossModel(name + "_down_lower_model", name + "_down_lower");

        getVariantBuilder(b).forAllStates(state -> {
            var facing = state.getValue(CosmosSpikeBlock.FACING);
            var part = state.getValue(CosmosSpikeBlock.PART);

            ModelFile model;
            if (facing == Direction.UP) {
                model = switch (part) {
                    case SINGLE -> upSingle;
                    case LOWER -> upLower;
                    case UPPER -> upUpper;
                };
            } else {
                model = switch (part) {
                    case SINGLE -> downSingle;
                    case UPPER -> downLower;
                    case LOWER -> downUpper;
                };
            }

            return ConfiguredModel.builder().modelFile(model).build();
        });
    }

    private ModelFile cubeModel(String name, ResourceLocation down, ResourceLocation up, ResourceLocation side, ResourceLocation particle, String renderType) {
        return models()
                .withExistingParent(name, "block/cube")
                .texture("down", down)
                .texture("up", up)
                .texture("north", side)
                .texture("east", side)
                .texture("south", side)
                .texture("west", side)
                .texture("particle", particle)
                .renderType(renderType);
    }

    private ModelFile crossModel(String modelName, String textureName) {
        return models()
                .withExistingParent(modelName, "block/cross")
                .texture("cross", modLoc("block/" + textureName))
                .renderType("cutout");
    }

    private void axisBlock(Block block, ModelFile model) {
        getVariantBuilder(block).forAllStates(state -> {
            int rotX = 0, rotY = 0;
            switch (state.getValue(BlockStateProperties.AXIS)) {
                case X -> { rotX = 90; rotY = 90; }
                case Z -> rotX = 90;
                default -> {}
            }
            return ConfiguredModel.builder().modelFile(model).rotationX(rotX).rotationY(rotY).build();
        });
    }

    private String name(Block block) {
        return ForgeRegistries.BLOCKS.getKey(block).getPath();
    }
}