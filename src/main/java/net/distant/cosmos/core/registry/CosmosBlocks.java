package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.block.*;
import net.distant.cosmos.core.block.ice.BrashIceBlocks;
import net.distant.cosmos.core.block.ice.MiscIceBlocks;
import net.distant.cosmos.core.block.lunar.BrecciaBlocks;
import net.distant.cosmos.core.block.lunar.LunarMiscBlocks;
import net.distant.cosmos.core.block.lunar.LunarOreBlocks;
import net.distant.cosmos.core.block.lunar.LunarRegolithBlocks;
import net.distant.cosmos.core.block.lunar.LunarStoneBlocks;
import net.distant.cosmos.core.block.mars.*;
import net.distant.cosmos.core.block.material.GlassBlocks;
import net.distant.cosmos.core.block.material.RawBlocks;
import net.distant.cosmos.core.block.material.SteelBlocks;
import net.distant.cosmos.core.block.mercury.MercuryBasaltBlocks;
import net.distant.cosmos.core.block.mercury.MercuryMiscBlocks;
import net.distant.cosmos.core.block.mercury.MercuryRegolithBlocks;
import net.distant.cosmos.core.block.mercury.MercuryStoneBlocks;
import net.distant.cosmos.core.block.pluto.PlutoMiscBlocks;
import net.distant.cosmos.core.block.titan.TitanFracturedBasaltBlocks;
import net.distant.cosmos.core.block.titan.TitanMiscBlocks;
import net.distant.cosmos.core.block.titan.TitanVolcanicSandstoneBlocks;
import net.distant.cosmos.core.block.venus.VenusAshstoneBlocks;
import net.distant.cosmos.core.block.venus.VenusBasaltBlocks;
import net.distant.cosmos.core.block.venus.VenusBlisterstoneBlocks;
import net.distant.cosmos.core.block.venus.VenusMiscBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class CosmosBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, CosmosMod.MODID);

    public static final RegistryObject<Block> LUNAR_DUST = BLOCKS.register("lunar_dust", LunarMiscBlocks.Dust::new);
    public static final RegistryObject<Block> LUNAR_COBBLESTONE = BLOCKS.register("lunar_cobblestone", LunarMiscBlocks.Cobblestone::new);
    public static final RegistryObject<Block> ANORTHITE = BLOCKS.register("anorthite", LunarMiscBlocks.Anorthite::new);
    public static final RegistryObject<Block> LUNAR_RUBBLE = BLOCKS.register("lunar_rubble", LunarMiscBlocks.Rubble::new);
    public static final RegistryObject<Block> CRUSHED_BASALT = BLOCKS.register("crushed_basalt", LunarMiscBlocks.CrushedBasalt::new);
    public static final RegistryObject<Block> BASALT_SPIKE = BLOCKS.register("basalt_spike", LunarMiscBlocks.BasaltSpike::new);

    public static final RegistryObject<Block> LUNAR_IRON_ORE = BLOCKS.register("lunar_iron_ore", LunarOreBlocks.LunarIronOre::new);
    public static final RegistryObject<Block> BASALT_IRON_ORE = BLOCKS.register("basalt_iron_ore", LunarOreBlocks.BasaltIronOre::new);
    public static final RegistryObject<Block> LUNAR_GOLD_ORE = BLOCKS.register("lunar_gold_ore", LunarOreBlocks.LunarGoldOre::new);
    public static final RegistryObject<Block> BASALT_GOLD_ORE = BLOCKS.register("basalt_gold_ore", LunarOreBlocks.BasaltGoldOre::new);
    public static final RegistryObject<Block> BASALT_TITANIUM_ORE = BLOCKS.register("basalt_titanium_ore", LunarOreBlocks.BasaltTitaniumOre::new);

    public static final RegistryObject<Block> BRECCIA = BLOCKS.register("breccia", BrecciaBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_BRECCIA = BLOCKS.register("polished_breccia", BrecciaBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_BRECCIA = BLOCKS.register("chiseled_breccia", BrecciaBlocks.Chiseled::new);
    public static final RegistryObject<Block> BRECCIA_BRICKS = BLOCKS.register("breccia_bricks", BrecciaBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_BRECCIA_BRICKS = BLOCKS.register("cracked_breccia_bricks", BrecciaBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> BRECCIA_PILLAR = BLOCKS.register("breccia_pillar", BrecciaBlocks.Pillar::new);

    public static final RegistryObject<Block> LUNAR_REGOLITH = BLOCKS.register("lunar_regolith", LunarRegolithBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_LUNAR_REGOLITH = BLOCKS.register("polished_lunar_regolith", LunarRegolithBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_LUNAR_REGOLITH = BLOCKS.register("chiseled_lunar_regolith", LunarRegolithBlocks.Chiseled::new);
    public static final RegistryObject<Block> LUNAR_REGOLITH_BRICKS = BLOCKS.register("lunar_regolith_bricks", LunarRegolithBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_LUNAR_REGOLITH_BRICKS = BLOCKS.register("cracked_lunar_regolith_bricks", LunarRegolithBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> LUNAR_REGOLITH_PILLAR = BLOCKS.register("lunar_regolith_pillar", LunarRegolithBlocks.Pillar::new);

    public static final RegistryObject<Block> LUNAR_STONE = BLOCKS.register("lunar_stone", LunarStoneBlocks.Base::new);
    public static final RegistryObject<Block> PACKED_LUNAR_STONE = BLOCKS.register("packed_lunar_stone", LunarStoneBlocks.Packed::new);
    public static final RegistryObject<Block> POLISHED_LUNAR_STONE = BLOCKS.register("polished_lunar_stone", LunarStoneBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_LUNAR_STONE = BLOCKS.register("chiseled_lunar_stone", LunarStoneBlocks.Chiseled::new);
    public static final RegistryObject<Block> LUNAR_STONE_BRICKS = BLOCKS.register("lunar_stone_bricks", LunarStoneBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_LUNAR_STONE_BRICKS = BLOCKS.register("cracked_lunar_stone_bricks", LunarStoneBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> LUNAR_STONE_PILLAR = BLOCKS.register("lunar_stone_pillar", LunarStoneBlocks.Pillar::new);

    public static final RegistryObject<Block> DRY_ICE = BLOCKS.register("dry_ice", MiscIceBlocks.DryIce::new);
    public static final RegistryObject<Block> MARTIAN_DUST = BLOCKS.register("martian_dust", MartianMiscBlocks.Dust::new);
    public static final RegistryObject<Block> MARTIAN_CLAY = BLOCKS.register("martian_clay", MartianMiscBlocks.Clay::new);
    public static final RegistryObject<Block> MARTIAN_DUST_LAYERS = BLOCKS.register("martian_dust_layers", LayeredMartianDustBlock::new);

    public static final RegistryObject<Block> MARTIAN_STONE = BLOCKS.register("martian_stone", MartianStoneBlocks.Base::new);
    public static final RegistryObject<Block> MARTIAN_COBBLESTONE = block("martian_cobblestone", Blocks.COBBLESTONE);
    public static final RegistryObject<Block> OCHRE_REGOLITH = BLOCKS.register("ochre_regolith", OchreRegolithBlocks.Base::new);

    public static final RegistryObject<Block> RUSTED_TUFF = block("rusted_tuff", Blocks.STONE);
    public static final RegistryObject<Block> RUST_SHALE = block("rust_shale", Blocks.STONE);
    public static final RegistryObject<Block> MARTIAN_SCORIA = block("martian_scoria", Blocks.STONE);
    public static final RegistryObject<Block> MARTIAN_GABBRO = block("martian_gabbro", Blocks.STONE);

    public static final RegistryObject<Block> REDSTONE_POWDER = BLOCKS.register("redstone_powder",
            () -> new RedstonePowderBlock(BlockBehaviour.Properties.copy(Blocks.SAND)));
    public static final RegistryObject<Block> RUBITITE = block("rubitite", Blocks.STONE);
    public static final RegistryObject<Block> REDROCK = block("redrock", Blocks.STONE);
    public static final RegistryObject<Block> BLOODSLATE = block("bloodslate", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> REDSTONE_RICH_MARTIAN_COBBLESTONE = block("redstone_rich_martian_cobblestone", Blocks.STONE);

    public static final RegistryObject<Block> FERRIC_STONE = block("ferric_stone", Blocks.STONE);
    public static final RegistryObject<Block> FERRIC_HUSK = block("ferric_husk", Blocks.STONE);

    public static final RegistryObject<Block> HEMATITE = BLOCKS.register("hematite",
            () -> new HematiteBlock(BlockBehaviour.Properties.copy(Blocks.STONE), HematiteBlock.HematiteWeatherState.NORMAL));
    public static final RegistryObject<Block> WEATHERED_HEMATITE = BLOCKS.register("weathered_hematite",
            () -> new HematiteBlock(BlockBehaviour.Properties.copy(Blocks.STONE), HematiteBlock.HematiteWeatherState.WEATHERED));
    public static final RegistryObject<Block> OXIDIZED_HEMATITE = BLOCKS.register("oxidized_hematite",
            () -> new HematiteBlock(BlockBehaviour.Properties.copy(Blocks.STONE), HematiteBlock.HematiteWeatherState.OXIDIZED));

    public static final RegistryObject<Block> SLAGSLATE = block("slagslate", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> SLAGSLATE_BRICKS = block("slagslate_bricks", Blocks.DEEPSLATE_BRICKS);
    public static final RegistryObject<Block> SLAGSLATE_TILES = block("slagslate_tiles", Blocks.DEEPSLATE_TILES);
    public static final RegistryObject<Block> FLAKING_SLAGSLATE = block("flaking_slagslate", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> FROSTED_SLAGSLATE = block("frosted_slagslate", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> JAGGED_SLAGSLATE = BLOCKS.register("jagged_slagslate",
            () -> new JaggedSlagslateBlock(BlockBehaviour.Properties.copy(Blocks.POINTED_DRIPSTONE)));

    public static final RegistryObject<Block> SLAGSLATE_IRON_ORE = block("slagslate_iron_ore", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> SLAGSLATE_TITANIUM_ORE = block("slagslate_titanium_ore", Blocks.DEEPSLATE);
    public static final RegistryObject<Block> SLAGSLATE_NICKEL_ORE = block("slagslate_nickel_ore", Blocks.DEEPSLATE);

    public static final RegistryObject<Block> UMBER_BASALT = block("umber_basalt", Blocks.BASALT);
    public static final RegistryObject<Block> UMBER_BASALT_BRICKS = block("umber_basalt_bricks", Blocks.BASALT);
    public static final RegistryObject<Block> UMBER_BASALT_PILLAR = pillar("umber_basalt_pillar", Blocks.BASALT);

    public static final RegistryObject<Block> UMBER_IRON_ORE = block("umber_iron_ore", Blocks.BASALT);
    public static final RegistryObject<Block> UMBER_TITANIUM_ORE = block("umber_titanium_ore", Blocks.BASALT);
    public static final RegistryObject<Block> UMBER_NICKEL_ORE = block("umber_nickel_ore", Blocks.BASALT);

    public static final RegistryObject<Block> MARTIAN_SCULPTURE = BLOCKS.register("martian_sculpture",
            () -> new MartianSculptureBlock(BlockBehaviour.Properties.copy(Blocks.STONE)));

    public static final RegistryObject<Block> PYROCLASTIC_STONE = BLOCKS.register("pyroclastic_stone", VenusMiscBlocks.PyroclasticStone::new);
    public static final RegistryObject<Block> SCORCHED_STONE = BLOCKS.register("scorched_stone", VenusMiscBlocks.ScorchedStone::new);
    public static final RegistryObject<Block> SEARED_STONE = BLOCKS.register("seared_stone", VenusMiscBlocks.SearedStone::new);

    public static final RegistryObject<Block> ASHSTONE = BLOCKS.register("ashstone", VenusAshstoneBlocks.Base::new);
    public static final RegistryObject<Block> ASH_BASALT = BLOCKS.register("ash_basalt", VenusAshstoneBlocks.Basalt::new);
    public static final RegistryObject<Block> POLISHED_ASHSTONE = BLOCKS.register("polished_ashstone", VenusAshstoneBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_ASHSTONE = BLOCKS.register("chiseled_ashstone", VenusAshstoneBlocks.Chiseled::new);
    public static final RegistryObject<Block> ASHSTONE_BRICKS = BLOCKS.register("ashstone_bricks", VenusAshstoneBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_ASHSTONE_BRICKS = BLOCKS.register("cracked_ashstone_bricks", VenusAshstoneBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> ASHSTONE_PILLAR = BLOCKS.register("ashstone_pillar", VenusAshstoneBlocks.Pillar::new);

    public static final RegistryObject<Block> BLISTERSTONE = BLOCKS.register("blisterstone", VenusBlisterstoneBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_BLISTERSTONE = BLOCKS.register("polished_blisterstone", VenusBlisterstoneBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_BLISTERSTONE = BLOCKS.register("chiseled_blisterstone", VenusBlisterstoneBlocks.Chiseled::new);
    public static final RegistryObject<Block> BLISTERSTONE_BRICKS = BLOCKS.register("blisterstone_bricks", VenusBlisterstoneBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_BLISTERSTONE_BRICKS = BLOCKS.register("cracked_blisterstone_bricks", VenusBlisterstoneBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> BLISTERSTONE_PILLAR = BLOCKS.register("blisterstone_pillar", VenusBlisterstoneBlocks.Pillar::new);

    public static final RegistryObject<Block> VENUSIAN_BASALT = BLOCKS.register("venusian_basalt", VenusBasaltBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_VENUSIAN_BASALT = BLOCKS.register("polished_venusian_basalt", VenusBasaltBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_VENUSIAN_BASALT = BLOCKS.register("chiseled_venusian_basalt", VenusBasaltBlocks.Chiseled::new);
    public static final RegistryObject<Block> VENUSIAN_BASALT_BRICKS = BLOCKS.register("venusian_basalt_bricks", VenusBasaltBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_VENUSIAN_BASALT_BRICKS = BLOCKS.register("cracked_venusian_basalt_bricks", VenusBasaltBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> VENUSIAN_BASALT_PILLAR = BLOCKS.register("venusian_basalt_pillar", VenusBasaltBlocks.Pillar::new);

    public static final RegistryObject<Block> SCORCHED_DUST = BLOCKS.register("scorched_dust", MercuryMiscBlocks.ScorchedDust::new);
    public static final RegistryObject<Block> IRON_SLITSTONE = BLOCKS.register("iron_slitstone", MercuryMiscBlocks.IronSlitstone::new);
    public static final RegistryObject<Block> IRON_VEINSTONE = BLOCKS.register("iron_veinstone", MercuryMiscBlocks.IronVeinstone::new);

    public static final RegistryObject<Block> MERCURIAN_BASALT = BLOCKS.register("mercurian_basalt", MercuryBasaltBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_MERCURIAN_BASALT = BLOCKS.register("polished_mercurian_basalt", MercuryBasaltBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_MERCURIAN_BASALT = BLOCKS.register("chiseled_mercurian_basalt", MercuryBasaltBlocks.Chiseled::new);
    public static final RegistryObject<Block> MERCURIAN_BASALT_BRICKS = BLOCKS.register("mercurian_basalt_bricks", MercuryBasaltBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_MERCURIAN_BASALT_BRICKS = BLOCKS.register("cracked_mercurian_basalt_bricks", MercuryBasaltBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> MERCURIAN_BASALT_PILLAR = BLOCKS.register("mercurian_basalt_pillar", MercuryBasaltBlocks.Pillar::new);

    public static final RegistryObject<Block> MERCURIAN_REGOLITH = BLOCKS.register("mercurian_regolith", MercuryRegolithBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_MERCURIAN_REGOLITH = BLOCKS.register("polished_mercurian_regolith", MercuryRegolithBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_MERCURIAN_REGOLITH = BLOCKS.register("chiseled_mercurian_regolith", MercuryRegolithBlocks.Chiseled::new);
    public static final RegistryObject<Block> MERCURIAN_REGOLITH_BRICKS = BLOCKS.register("mercurian_regolith_bricks", MercuryRegolithBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_MERCURIAN_REGOLITH_BRICKS = BLOCKS.register("cracked_mercurian_regolith_bricks", MercuryRegolithBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> MERCURIAN_REGOLITH_PILLAR = BLOCKS.register("mercurian_regolith_pillar", MercuryRegolithBlocks.Pillar::new);

    public static final RegistryObject<Block> MERCURIAN_STONE = BLOCKS.register("mercurian_stone", MercuryStoneBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_MERCURIAN_STONE = BLOCKS.register("polished_mercurian_stone", MercuryStoneBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_MERCURIAN_STONE = BLOCKS.register("chiseled_mercurian_stone", MercuryStoneBlocks.Chiseled::new);
    public static final RegistryObject<Block> MERCURIAN_STONE_BRICKS = BLOCKS.register("mercurian_stone_bricks", MercuryStoneBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_MERCURIAN_STONE_BRICKS = BLOCKS.register("cracked_mercurian_stone_bricks", MercuryStoneBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> MERCURIAN_STONE_PILLAR = BLOCKS.register("mercurian_stone_pillar", MercuryStoneBlocks.Pillar::new);

    public static final RegistryObject<Block> VOLCANIC_SAND = BLOCKS.register("volcanic_sand", TitanMiscBlocks.VolcanicSand::new);

    public static final RegistryObject<Block> FRACTURED_BASALT = BLOCKS.register("fractured_basalt", TitanFracturedBasaltBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_FRACTURED_BASALT = BLOCKS.register("polished_fractured_basalt", TitanFracturedBasaltBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_FRACTURED_BASALT = BLOCKS.register("chiseled_fractured_basalt", TitanFracturedBasaltBlocks.Chiseled::new);
    public static final RegistryObject<Block> FRACTURED_BASALT_BRICKS = BLOCKS.register("fractured_basalt_bricks", TitanFracturedBasaltBlocks.Bricks::new);
    public static final RegistryObject<Block> SHATTERED_BASALT_BRICKS = BLOCKS.register("shattered_basalt_bricks", TitanFracturedBasaltBlocks.ShatteredBricks::new);
    public static final RegistryObject<Block> FRACTURED_BASALT_PILLAR = BLOCKS.register("fractured_basalt_pillar", TitanFracturedBasaltBlocks.Pillar::new);
    public static final RegistryObject<Block> FRACTURED_BASALT_TILES = BLOCKS.register("fractured_basalt_tiles", TitanFracturedBasaltBlocks.Tiles::new);
    public static final RegistryObject<Block> SHATTERED_BASALT_TILES = BLOCKS.register("shattered_basalt_tiles", TitanFracturedBasaltBlocks.ShatteredTiles::new);

    public static final RegistryObject<Block> VOLCANIC_SANDSTONE = BLOCKS.register("volcanic_sandstone", TitanVolcanicSandstoneBlocks.Base::new);
    public static final RegistryObject<Block> SMOOTH_VOLCANIC_SANDSTONE = BLOCKS.register("smooth_volcanic_sandstone", TitanVolcanicSandstoneBlocks.Smooth::new);
    public static final RegistryObject<Block> CHISELED_VOLCANIC_SANDSTONE = BLOCKS.register("chiseled_volcanic_sandstone", TitanVolcanicSandstoneBlocks.Chiseled::new);
    public static final RegistryObject<Block> CUT_VOLCANIC_SANDSTONE = BLOCKS.register("cut_volcanic_sandstone", TitanVolcanicSandstoneBlocks.Cut::new);

    public static final RegistryObject<Block> RED_SNOW = BLOCKS.register("red_snow", PlutoMiscBlocks.RedSnow::new);
    public static final RegistryObject<Block> PACKED_RED_SNOW = BLOCKS.register("packed_red_snow", PlutoMiscBlocks.PackedRedSnow::new);

    public static final RegistryObject<Block> BRASH_ICE = BLOCKS.register("brash_ice", BrashIceBlocks.Base::new);
    public static final RegistryObject<Block> POLISHED_BRASH_ICE = BLOCKS.register("polished_brash_ice", BrashIceBlocks.Polished::new);
    public static final RegistryObject<Block> CHISELED_BRASH_ICE = BLOCKS.register("chiseled_brash_ice", BrashIceBlocks.Chiseled::new);
    public static final RegistryObject<Block> BRASH_ICE_BRICKS = BLOCKS.register("brash_ice_bricks", BrashIceBlocks.Bricks::new);
    public static final RegistryObject<Block> CRACKED_BRASH_ICE = BLOCKS.register("cracked_brash_ice", BrashIceBlocks.Cracked::new);
    public static final RegistryObject<Block> CRACKED_BRASH_ICE_BRICKS = BLOCKS.register("cracked_brash_ice_bricks", BrashIceBlocks.CrackedBricks::new);
    public static final RegistryObject<Block> BRASH_ICE_PILLAR = BLOCKS.register("brash_ice_pillar", BrashIceBlocks.Pillar::new);

    public static final RegistryObject<Block> SOFT_ICE = BLOCKS.register("soft_ice", MiscIceBlocks.SoftIce::new);
    public static final RegistryObject<Block> SOFT_ICE_BRICKS = BLOCKS.register("soft_ice_bricks", MiscIceBlocks.SoftIceBricks::new);
    public static final RegistryObject<Block> DENSE_ICE = BLOCKS.register("dense_ice", MiscIceBlocks.DenseIce::new);
    public static final RegistryObject<Block> SLEET_ICE = BLOCKS.register("sleet_ice", MiscIceBlocks.SleetIce::new);

    public static final RegistryObject<Block> STEEL_BLOCK = BLOCKS.register("steel_block", SteelBlocks.Base::new);
    public static final RegistryObject<Block> CUT_STEEL_BLOCK = BLOCKS.register("cut_steel_block", SteelBlocks.Cut::new);
    public static final RegistryObject<Block> FOLDED_STEEL_BLOCK = BLOCKS.register("folded_steel_block", SteelBlocks.Folded::new);
    public static final RegistryObject<Block> GROOVED_STEEL_BLOCK = BLOCKS.register("grooved_steel_block", SteelBlocks.Grooved::new);
    public static final RegistryObject<Block> PITTED_STEEL_BLOCK = BLOCKS.register("pitted_steel_block", SteelBlocks.Pitted::new);
    public static final RegistryObject<Block> RIVETED_STEEL_BLOCK = BLOCKS.register("riveted_steel_block", SteelBlocks.Riveted::new);
    public static final RegistryObject<Block> STEEL_SCAFFOLDING = BLOCKS.register("steel_scaffolding", SteelBlocks.Scaffold::new);

    public static final RegistryObject<Block> BLASTPROOF_GLASS = BLOCKS.register("blastproof_glass", GlassBlocks.Blastproof::new);

    public static final RegistryObject<Block> RAW_NICKEL_BLOCK = block("raw_nickel_block", Blocks.RAW_IRON_BLOCK);
    public static final RegistryObject<Block> NICKEL_BLOCK = block("nickel_block", Blocks.IRON_BLOCK);
    public static final RegistryObject<Block> POLISHED_NICKEL = block("polished_nickel", Blocks.IRON_BLOCK);
    public static final RegistryObject<Block> NICKEL_PLATING = block("nickel_plating", Blocks.IRON_BLOCK);
    public static final RegistryObject<Block> NICKEL_TILES = block("nickel_tiles", Blocks.IRON_BLOCK);
    public static final RegistryObject<Block> CHISELED_NICKEL = block("chiseled_nickel", Blocks.IRON_BLOCK);
    public static final RegistryObject<Block> NICKEL_SHIELDING = BLOCKS.register("nickel_shielding",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(15f, 100f)));

    public static final RegistryObject<Block> CHARGED_QUARTZ_BASE = BLOCKS.register("charged_quartz_base",
            () -> new ChargedQuartzBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.CHARGED_QUARTZ::get, true));
    public static final RegistryObject<Block> CHARGED_QUARTZ = BLOCKS.register("charged_quartz_block",
            () -> new ChargedQuartzBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.CHARGED_QUARTZ::get, false));
    public static final RegistryObject<Block> PURE_CHARGED_QUARTZ_BASE = BLOCKS.register("pure_charged_quartz_base",
            () -> new ChargedQuartzBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.PURE_CHARGED_QUARTZ::get, true));
    public static final RegistryObject<Block> PURE_CHARGED_QUARTZ = BLOCKS.register("pure_charged_quartz_block",
            () -> new ChargedQuartzBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.PURE_CHARGED_QUARTZ::get, false));

    public static final RegistryObject<Block> CHARGED_QUARTZ_FRAGMENT_BASE = BLOCKS.register("charged_quartz_fragment_base",
            () -> new ChargedQuartzFragmentBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.CHARGED_QUARTZ_FRAGMENT::get, true));
    public static final RegistryObject<Block> CHARGED_QUARTZ_FRAGMENT = BLOCKS.register("charged_quartz_fragment",
            () -> new ChargedQuartzFragmentBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.CHARGED_QUARTZ_FRAGMENT::get, false));
    public static final RegistryObject<Block> PURE_CHARGED_QUARTZ_FRAGMENT_BASE = BLOCKS.register("pure_charged_quartz_fragment_base",
            () -> new ChargedQuartzFragmentBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT::get, true));
    public static final RegistryObject<Block> PURE_CHARGED_QUARTZ_FRAGMENT = BLOCKS.register("pure_charged_quartz_fragment",
            () -> new ChargedQuartzFragmentBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK),
                    CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT::get, false));

    public static final RegistryObject<Block> FLAG = BLOCKS.register("flag", FlagBlock::new);
    public static final RegistryObject<Block> FLAG_TOP = BLOCKS.register("flag_top", FlagTopBlock::new);

    public static final RegistryObject<Block> GRAPHITE_BLOCK = BLOCKS.register("graphite", RawBlocks.Graphite::new);
    public static final RegistryObject<Block> CARBON_BLOCK = BLOCKS.register("carbon", RawBlocks.Carbon::new);
    public static final RegistryObject<Block> IRON_RICH_DEEPSLATE = BLOCKS.register("iron_rich_deepslate", RawBlocks.IronRichDeepslate::new);

    public static class TAGS {
        public static final TagKey<Block> MOON_UNDERGROUND_BLOCKS = BlockTags.create(new ResourceLocation(CosmosMod.MODID, "moon_underground_blocks"));
        public static final TagKey<Block> MOON_BOILED_FIELDS_SURFACE_BLOCKS = BlockTags.create(new ResourceLocation(CosmosMod.MODID, "moon_boiled_fields_surface_blocks"));
        public static final TagKey<Block> MOON_JAGGED_LANDS_SURFACE_BLOCKS = BlockTags.create(new ResourceLocation(CosmosMod.MODID, "moon_jagged_lands_surface_blocks"));
    }

    private static RegistryObject<Block> block(String name, Block base) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(base)));
    }

    private static RegistryObject<Block> pillar(String name, Block base) {
        return BLOCKS.register(name, () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(base)));
    }
}