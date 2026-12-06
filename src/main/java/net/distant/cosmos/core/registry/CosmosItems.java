package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.item.marshmallow.MarshmallowItem;
import net.distant.cosmos.core.item.marshmallow.MarshmallowOnAStickItem;
import net.distant.cosmos.core.item.marshmallow.RoastingStickItem;
import net.distant.cosmos.core.item.blackhole.BlackholeGrenadeItem;
import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.distant.cosmos.core.item.flag.FlagItem;
import net.distant.cosmos.core.item.steelball.SteelBallItem;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.distant.cosmos.core.network.suit.SpaceSuitItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public class CosmosItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CosmosMod.MODID);

    public static final Map<SteelBallType, RegistryObject<Item>> STEEL_BALLS = new EnumMap<>(SteelBallType.class);

    static {
        for (SteelBallType type : SteelBallType.values()) {
            STEEL_BALLS.put(type, ITEMS.register(type.registryName(), () -> new SteelBallItem(type, new Item.Properties().stacksTo(1))));
        }
    }

    public static final RegistryObject<Item> BLACKHOLE_GRENADE = ITEMS.register("blackhole_grenade", () -> new BlackholeGrenadeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BLAST_CHARGE = ITEMS.register("blast_charge", () -> new BlastChargeItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SPACE_SUIT_HELMET = ITEMS.register("space_suit_helmet", SpaceSuitItem.Helmet::new);
    public static final RegistryObject<Item> SPACE_SUIT_CHESTPLATE = ITEMS.register("space_suit_chestplate", SpaceSuitItem.Chestplate::new);
    public static final RegistryObject<Item> SPACE_SUIT_LEGGINGS = ITEMS.register("space_suit_leggings", SpaceSuitItem.Leggings::new);
    public static final RegistryObject<Item> SPACE_SUIT_BOOTS = ITEMS.register("space_suit_boots", SpaceSuitItem.Boots::new);

    public static final RegistryObject<Item> ROASTING_STICK = ITEMS.register("roasting_stick", () -> new RoastingStickItem(new Item.Properties()));
    public static final RegistryObject<Item> MARSHMALLOW = ITEMS.register("marshmallow", () -> new MarshmallowItem(new Item.Properties()));
    public static final RegistryObject<Item> MARSHMALLOW_ON_A_STICK = ITEMS.register("marshmallow_on_a_stick", () -> new MarshmallowOnAStickItem(new Item.Properties()));

    public static final RegistryObject<Item> STEEL_INGOT = ITEMS.register("steel_ingot", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> RAW_TITANIUM = ITEMS.register("raw_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TITANIUM_INGOT = ITEMS.register("titanium_ingot", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> RAW_NICKEL = ITEMS.register("raw_nickel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NICKEL_INGOT = ITEMS.register("nickel_ingot", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> CHARGED_QUARTZ = ITEMS.register("charged_quartz", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> LUNAR_DUST = fromBlock(CosmosBlocks.LUNAR_DUST);
    public static final RegistryObject<Item> LUNAR_COBBLESTONE = fromBlock(CosmosBlocks.LUNAR_COBBLESTONE);
    public static final RegistryObject<Item> ANORTHITE = fromBlock(CosmosBlocks.ANORTHITE);
    public static final RegistryObject<Item> LUNAR_RUBBLE = fromBlock(CosmosBlocks.LUNAR_RUBBLE);
    public static final RegistryObject<Item> CRUSHED_BASALT = fromBlock(CosmosBlocks.CRUSHED_BASALT);
    public static final RegistryObject<Item> BASALT_SPIKE = fromBlock(CosmosBlocks.BASALT_SPIKE);

    public static final RegistryObject<Item> LUNAR_IRON_ORE = fromBlock(CosmosBlocks.LUNAR_IRON_ORE);
    public static final RegistryObject<Item> BASALT_IRON_ORE = fromBlock(CosmosBlocks.BASALT_IRON_ORE);
    public static final RegistryObject<Item> LUNAR_GOLD_ORE = fromBlock(CosmosBlocks.LUNAR_GOLD_ORE);
    public static final RegistryObject<Item> BASALT_GOLD_ORE = fromBlock(CosmosBlocks.BASALT_GOLD_ORE);
    public static final RegistryObject<Item> BASALT_TITANIUM_ORE = fromBlock(CosmosBlocks.BASALT_TITANIUM_ORE);

    public static final RegistryObject<Item> BRECCIA = fromBlock(CosmosBlocks.BRECCIA);
    public static final RegistryObject<Item> POLISHED_BRECCIA = fromBlock(CosmosBlocks.POLISHED_BRECCIA);
    public static final RegistryObject<Item> CHISELED_BRECCIA = fromBlock(CosmosBlocks.CHISELED_BRECCIA);
    public static final RegistryObject<Item> BRECCIA_BRICKS = fromBlock(CosmosBlocks.BRECCIA_BRICKS);
    public static final RegistryObject<Item> CRACKED_BRECCIA_BRICKS = fromBlock(CosmosBlocks.CRACKED_BRECCIA_BRICKS);
    public static final RegistryObject<Item> BRECCIA_PILLAR = fromBlock(CosmosBlocks.BRECCIA_PILLAR);

    public static final RegistryObject<Item> LUNAR_REGOLITH = fromBlock(CosmosBlocks.LUNAR_REGOLITH);
    public static final RegistryObject<Item> POLISHED_LUNAR_REGOLITH = fromBlock(CosmosBlocks.POLISHED_LUNAR_REGOLITH);
    public static final RegistryObject<Item> CHISELED_LUNAR_REGOLITH = fromBlock(CosmosBlocks.CHISELED_LUNAR_REGOLITH);
    public static final RegistryObject<Item> LUNAR_REGOLITH_BRICKS = fromBlock(CosmosBlocks.LUNAR_REGOLITH_BRICKS);
    public static final RegistryObject<Item> CRACKED_LUNAR_REGOLITH_BRICKS = fromBlock(CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS);
    public static final RegistryObject<Item> LUNAR_REGOLITH_PILLAR = fromBlock(CosmosBlocks.LUNAR_REGOLITH_PILLAR);

    public static final RegistryObject<Item> LUNAR_STONE = fromBlock(CosmosBlocks.LUNAR_STONE);
    public static final RegistryObject<Item> PACKED_LUNAR_STONE = fromBlock(CosmosBlocks.PACKED_LUNAR_STONE);
    public static final RegistryObject<Item> POLISHED_LUNAR_STONE = fromBlock(CosmosBlocks.POLISHED_LUNAR_STONE);
    public static final RegistryObject<Item> CHISELED_LUNAR_STONE = fromBlock(CosmosBlocks.CHISELED_LUNAR_STONE);
    public static final RegistryObject<Item> LUNAR_STONE_BRICKS = fromBlock(CosmosBlocks.LUNAR_STONE_BRICKS);
    public static final RegistryObject<Item> CRACKED_LUNAR_STONE_BRICKS = fromBlock(CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS);
    public static final RegistryObject<Item> LUNAR_STONE_PILLAR = fromBlock(CosmosBlocks.LUNAR_STONE_PILLAR);

    public static final RegistryObject<Item> DRY_ICE = fromBlock(CosmosBlocks.DRY_ICE);
    public static final RegistryObject<Item> MARTIAN_DUST = fromBlock(CosmosBlocks.MARTIAN_DUST);
    public static final RegistryObject<Item> MARTIAN_CLAY = fromBlock(CosmosBlocks.MARTIAN_CLAY);
    public static final RegistryObject<Item> MARTIAN_DUST_LAYERS = fromBlock(CosmosBlocks.MARTIAN_DUST_LAYERS);

    public static final RegistryObject<Item> MARTIAN_STONE = fromBlock(CosmosBlocks.MARTIAN_STONE);
    public static final RegistryObject<Item> MARTIAN_COBBLESTONE = fromBlock(CosmosBlocks.MARTIAN_COBBLESTONE);
    public static final RegistryObject<Item> MARTIAN_REGOLITH = fromBlock(CosmosBlocks.OCHRE_REGOLITH);

    public static final RegistryObject<Item> RUSTED_TUFF = fromBlock(CosmosBlocks.RUSTED_TUFF);
    public static final RegistryObject<Item> RUST_SHALE = fromBlock(CosmosBlocks.RUST_SHALE);
    public static final RegistryObject<Item> MARTIAN_SCORIA = fromBlock(CosmosBlocks.MARTIAN_SCORIA);
    public static final RegistryObject<Item> MARTIAN_GABBRO = fromBlock(CosmosBlocks.MARTIAN_GABBRO);

    public static final RegistryObject<Item> REDSTONE_POWDER = fromBlock(CosmosBlocks.REDSTONE_POWDER);
    public static final RegistryObject<Item> RUBITITE = fromBlock(CosmosBlocks.RUBITITE);
    public static final RegistryObject<Item> REDROCK = fromBlock(CosmosBlocks.REDROCK);
    public static final RegistryObject<Item> BLOODSLATE = fromBlock(CosmosBlocks.BLOODSLATE);
    public static final RegistryObject<Item> REDSTONE_RICH_MARTIAN_COBBLESTONE = fromBlock(CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE);

    public static final RegistryObject<Item> FERRIC_STONE = fromBlock(CosmosBlocks.FERRIC_STONE);
    public static final RegistryObject<Item> FERRIC_HUSK = fromBlock(CosmosBlocks.FERRIC_HUSK);

    public static final RegistryObject<Item> HEMATITE = fromBlock(CosmosBlocks.HEMATITE);
    public static final RegistryObject<Item> WEATHERED_HEMATITE = fromBlock(CosmosBlocks.WEATHERED_HEMATITE);
    public static final RegistryObject<Item> OXIDIZED_HEMATITE = fromBlock(CosmosBlocks.OXIDIZED_HEMATITE);

    public static final RegistryObject<Item> SLAGSLATE = fromBlock(CosmosBlocks.SLAGSLATE);
    public static final RegistryObject<Item> SLAGSLATE_BRICKS = fromBlock(CosmosBlocks.SLAGSLATE_BRICKS);
    public static final RegistryObject<Item> SLAGSLATE_TILES = fromBlock(CosmosBlocks.SLAGSLATE_TILES);
    public static final RegistryObject<Item> FLAKING_SLAGSLATE = fromBlock(CosmosBlocks.FLAKING_SLAGSLATE);
    public static final RegistryObject<Item> FROSTED_SLAGSLATE = fromBlock(CosmosBlocks.FROSTED_SLAGSLATE);
    public static final RegistryObject<Item> JAGGED_SLAGSLATE = fromBlock(CosmosBlocks.JAGGED_SLAGSLATE);

    public static final RegistryObject<Item> SLAGSLATE_IRON_ORE = fromBlock(CosmosBlocks.SLAGSLATE_IRON_ORE);
    public static final RegistryObject<Item> SLAGSLATE_TITANIUM_ORE = fromBlock(CosmosBlocks.SLAGSLATE_TITANIUM_ORE);
    public static final RegistryObject<Item> SLAGSLATE_NICKEL_ORE = fromBlock(CosmosBlocks.SLAGSLATE_NICKEL_ORE);

    public static final RegistryObject<Item> UMBER_BASALT = fromBlock(CosmosBlocks.UMBER_BASALT);
    public static final RegistryObject<Item> UMBER_BASALT_BRICKS = fromBlock(CosmosBlocks.UMBER_BASALT_BRICKS);
    public static final RegistryObject<Item> UMBER_BASALT_PILLAR = fromBlock(CosmosBlocks.UMBER_BASALT_PILLAR);

    public static final RegistryObject<Item> UMBER_IRON_ORE = fromBlock(CosmosBlocks.UMBER_IRON_ORE);
    public static final RegistryObject<Item> UMBER_TITANIUM_ORE = fromBlock(CosmosBlocks.UMBER_TITANIUM_ORE);
    public static final RegistryObject<Item> UMBER_NICKEL_ORE = fromBlock(CosmosBlocks.UMBER_NICKEL_ORE);

    public static final RegistryObject<Item> MARTIAN_SCULPTURE = fromBlock(CosmosBlocks.MARTIAN_SCULPTURE);

    public static final RegistryObject<Item> PYROCLASTIC_STONE = fromBlock(CosmosBlocks.PYROCLASTIC_STONE);
    public static final RegistryObject<Item> SCORCHED_STONE = fromBlock(CosmosBlocks.SCORCHED_STONE);
    public static final RegistryObject<Item> SEARED_STONE = fromBlock(CosmosBlocks.SEARED_STONE);

    public static final RegistryObject<Item> ASHSTONE = fromBlock(CosmosBlocks.ASHSTONE);
    public static final RegistryObject<Item> ASH_BASALT = fromBlock(CosmosBlocks.ASH_BASALT);
    public static final RegistryObject<Item> POLISHED_ASHSTONE = fromBlock(CosmosBlocks.POLISHED_ASHSTONE);
    public static final RegistryObject<Item> CHISELED_ASHSTONE = fromBlock(CosmosBlocks.CHISELED_ASHSTONE);
    public static final RegistryObject<Item> ASHSTONE_BRICKS = fromBlock(CosmosBlocks.ASHSTONE_BRICKS);
    public static final RegistryObject<Item> CRACKED_ASHSTONE_BRICKS = fromBlock(CosmosBlocks.CRACKED_ASHSTONE_BRICKS);
    public static final RegistryObject<Item> ASHSTONE_PILLAR = fromBlock(CosmosBlocks.ASHSTONE_PILLAR);

    public static final RegistryObject<Item> BLISTERSTONE = fromBlock(CosmosBlocks.BLISTERSTONE);
    public static final RegistryObject<Item> POLISHED_BLISTERSTONE = fromBlock(CosmosBlocks.POLISHED_BLISTERSTONE);
    public static final RegistryObject<Item> CHISELED_BLISTERSTONE = fromBlock(CosmosBlocks.CHISELED_BLISTERSTONE);
    public static final RegistryObject<Item> BLISTERSTONE_BRICKS = fromBlock(CosmosBlocks.BLISTERSTONE_BRICKS);
    public static final RegistryObject<Item> CRACKED_BLISTERSTONE_BRICKS = fromBlock(CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS);
    public static final RegistryObject<Item> BLISTERSTONE_PILLAR = fromBlock(CosmosBlocks.BLISTERSTONE_PILLAR);

    public static final RegistryObject<Item> VENUSIAN_BASALT = fromBlock(CosmosBlocks.VENUSIAN_BASALT);
    public static final RegistryObject<Item> POLISHED_VENUSIAN_BASALT = fromBlock(CosmosBlocks.POLISHED_VENUSIAN_BASALT);
    public static final RegistryObject<Item> CHISELED_VENUSIAN_BASALT = fromBlock(CosmosBlocks.CHISELED_VENUSIAN_BASALT);
    public static final RegistryObject<Item> VENUSIAN_BASALT_BRICKS = fromBlock(CosmosBlocks.VENUSIAN_BASALT_BRICKS);
    public static final RegistryObject<Item> CRACKED_VENUSIAN_BASALT_BRICKS = fromBlock(CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS);
    public static final RegistryObject<Item> VENUSIAN_BASALT_PILLAR = fromBlock(CosmosBlocks.VENUSIAN_BASALT_PILLAR);

    public static final RegistryObject<Item> SCORCHED_DUST = fromBlock(CosmosBlocks.SCORCHED_DUST);
    public static final RegistryObject<Item> IRON_SLITSTONE = fromBlock(CosmosBlocks.IRON_SLITSTONE);
    public static final RegistryObject<Item> IRON_VEINSTONE = fromBlock(CosmosBlocks.IRON_VEINSTONE);

    public static final RegistryObject<Item> MERCURIAN_BASALT = fromBlock(CosmosBlocks.MERCURIAN_BASALT);
    public static final RegistryObject<Item> POLISHED_MERCURIAN_BASALT = fromBlock(CosmosBlocks.POLISHED_MERCURIAN_BASALT);
    public static final RegistryObject<Item> CHISELED_MERCURIAN_BASALT = fromBlock(CosmosBlocks.CHISELED_MERCURIAN_BASALT);
    public static final RegistryObject<Item> MERCURIAN_BASALT_BRICKS = fromBlock(CosmosBlocks.MERCURIAN_BASALT_BRICKS);
    public static final RegistryObject<Item> CRACKED_MERCURIAN_BASALT_BRICKS = fromBlock(CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS);
    public static final RegistryObject<Item> MERCURIAN_BASALT_PILLAR = fromBlock(CosmosBlocks.MERCURIAN_BASALT_PILLAR);

    public static final RegistryObject<Item> MERCURIAN_REGOLITH = fromBlock(CosmosBlocks.MERCURIAN_REGOLITH);
    public static final RegistryObject<Item> POLISHED_MERCURIAN_REGOLITH = fromBlock(CosmosBlocks.POLISHED_MERCURIAN_REGOLITH);
    public static final RegistryObject<Item> CHISELED_MERCURIAN_REGOLITH = fromBlock(CosmosBlocks.CHISELED_MERCURIAN_REGOLITH);
    public static final RegistryObject<Item> MERCURIAN_REGOLITH_BRICKS = fromBlock(CosmosBlocks.MERCURIAN_REGOLITH_BRICKS);
    public static final RegistryObject<Item> CRACKED_MERCURIAN_REGOLITH_BRICKS = fromBlock(CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS);
    public static final RegistryObject<Item> MERCURIAN_REGOLITH_PILLAR = fromBlock(CosmosBlocks.MERCURIAN_REGOLITH_PILLAR);

    public static final RegistryObject<Item> MERCURIAN_STONE = fromBlock(CosmosBlocks.MERCURIAN_STONE);
    public static final RegistryObject<Item> POLISHED_MERCURIAN_STONE = fromBlock(CosmosBlocks.POLISHED_MERCURIAN_STONE);
    public static final RegistryObject<Item> CHISELED_MERCURIAN_STONE = fromBlock(CosmosBlocks.CHISELED_MERCURIAN_STONE);
    public static final RegistryObject<Item> MERCURIAN_STONE_BRICKS = fromBlock(CosmosBlocks.MERCURIAN_STONE_BRICKS);
    public static final RegistryObject<Item> CRACKED_MERCURIAN_STONE_BRICKS = fromBlock(CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS);
    public static final RegistryObject<Item> MERCURIAN_STONE_PILLAR = fromBlock(CosmosBlocks.MERCURIAN_STONE_PILLAR);

    public static final RegistryObject<Item> VOLCANIC_SAND = fromBlock(CosmosBlocks.VOLCANIC_SAND);

    public static final RegistryObject<Item> FRACTURED_BASALT = fromBlock(CosmosBlocks.FRACTURED_BASALT);
    public static final RegistryObject<Item> POLISHED_FRACTURED_BASALT = fromBlock(CosmosBlocks.POLISHED_FRACTURED_BASALT);
    public static final RegistryObject<Item> CHISELED_FRACTURED_BASALT = fromBlock(CosmosBlocks.CHISELED_FRACTURED_BASALT);
    public static final RegistryObject<Item> FRACTURED_BASALT_BRICKS = fromBlock(CosmosBlocks.FRACTURED_BASALT_BRICKS);
    public static final RegistryObject<Item> SHATTERED_BASALT_BRICKS = fromBlock(CosmosBlocks.SHATTERED_BASALT_BRICKS);
    public static final RegistryObject<Item> FRACTURED_BASALT_PILLAR = fromBlock(CosmosBlocks.FRACTURED_BASALT_PILLAR);
    public static final RegistryObject<Item> FRACTURED_BASALT_TILES = fromBlock(CosmosBlocks.FRACTURED_BASALT_TILES);
    public static final RegistryObject<Item> SHATTERED_BASALT_TILES = fromBlock(CosmosBlocks.SHATTERED_BASALT_TILES);

    public static final RegistryObject<Item> VOLCANIC_SANDSTONE = fromBlock(CosmosBlocks.VOLCANIC_SANDSTONE);
    public static final RegistryObject<Item> SMOOTH_VOLCANIC_SANDSTONE = fromBlock(CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE);
    public static final RegistryObject<Item> CHISELED_VOLCANIC_SANDSTONE = fromBlock(CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE);
    public static final RegistryObject<Item> CUT_VOLCANIC_SANDSTONE = fromBlock(CosmosBlocks.CUT_VOLCANIC_SANDSTONE);

    public static final RegistryObject<Item> RED_SNOW = fromBlock(CosmosBlocks.RED_SNOW);
    public static final RegistryObject<Item> PACKED_RED_SNOW = fromBlock(CosmosBlocks.PACKED_RED_SNOW);

    public static final RegistryObject<Item> BRASH_ICE = fromBlock(CosmosBlocks.BRASH_ICE);
    public static final RegistryObject<Item> POLISHED_BRASH_ICE = fromBlock(CosmosBlocks.POLISHED_BRASH_ICE);
    public static final RegistryObject<Item> CHISELED_BRASH_ICE = fromBlock(CosmosBlocks.CHISELED_BRASH_ICE);
    public static final RegistryObject<Item> BRASH_ICE_BRICKS = fromBlock(CosmosBlocks.BRASH_ICE_BRICKS);
    public static final RegistryObject<Item> CRACKED_BRASH_ICE = fromBlock(CosmosBlocks.CRACKED_BRASH_ICE);
    public static final RegistryObject<Item> CRACKED_BRASH_ICE_BRICKS = fromBlock(CosmosBlocks.CRACKED_BRASH_ICE_BRICKS);
    public static final RegistryObject<Item> BRASH_ICE_PILLAR = fromBlock(CosmosBlocks.BRASH_ICE_PILLAR);

    public static final RegistryObject<Item> SOFT_ICE = fromBlock(CosmosBlocks.SOFT_ICE);
    public static final RegistryObject<Item> SOFT_ICE_BRICKS = fromBlock(CosmosBlocks.SOFT_ICE_BRICKS);
    public static final RegistryObject<Item> DENSE_ICE = fromBlock(CosmosBlocks.DENSE_ICE);
    public static final RegistryObject<Item> SLEET_ICE = fromBlock(CosmosBlocks.SLEET_ICE);

    public static final RegistryObject<Item> STEEL_BLOCK = fromBlock(CosmosBlocks.STEEL_BLOCK);
    public static final RegistryObject<Item> CUT_STEEL_BLOCK = fromBlock(CosmosBlocks.CUT_STEEL_BLOCK);
    public static final RegistryObject<Item> FOLDED_STEEL_BLOCK = fromBlock(CosmosBlocks.FOLDED_STEEL_BLOCK);
    public static final RegistryObject<Item> GROOVED_STEEL_BLOCK = fromBlock(CosmosBlocks.GROOVED_STEEL_BLOCK);
    public static final RegistryObject<Item> PITTED_STEEL_BLOCK = fromBlock(CosmosBlocks.PITTED_STEEL_BLOCK);
    public static final RegistryObject<Item> RIVETED_STEEL_BLOCK = fromBlock(CosmosBlocks.RIVETED_STEEL_BLOCK);
    public static final RegistryObject<Item> STEEL_SCAFFOLDING = fromBlock(CosmosBlocks.STEEL_SCAFFOLDING);

    public static final RegistryObject<Item> BLASTPROOF_GLASS = fromBlock(CosmosBlocks.BLASTPROOF_GLASS);

    public static final RegistryObject<Item> RAW_NICKEL_BLOCK = fromBlock(CosmosBlocks.RAW_NICKEL_BLOCK);
    public static final RegistryObject<Item> NICKEL_BLOCK = fromBlock(CosmosBlocks.NICKEL_BLOCK);
    public static final RegistryObject<Item> POLISHED_NICKEL = fromBlock(CosmosBlocks.POLISHED_NICKEL);
    public static final RegistryObject<Item> NICKEL_PLATING = fromBlock(CosmosBlocks.NICKEL_PLATING);
    public static final RegistryObject<Item> NICKEL_TILES = fromBlock(CosmosBlocks.NICKEL_TILES);
    public static final RegistryObject<Item> CHISELED_NICKEL = fromBlock(CosmosBlocks.CHISELED_NICKEL);
    public static final RegistryObject<Item> NICKEL_SHIELDING = fromBlockCustomProperties(CosmosBlocks.NICKEL_SHIELDING, new Item.Properties().fireResistant());

    public static final RegistryObject<Item> CHARGED_QUARTZ_BLOCK_BASE = fromBlock(CosmosBlocks.CHARGED_QUARTZ_BASE);
    public static final RegistryObject<Item> CHARGED_QUARTZ_BLOCK = fromBlock(CosmosBlocks.CHARGED_QUARTZ);
    public static final RegistryObject<Item> PURE_CHARGED_QUARTZ_BLOCK_BASE = fromBlock(CosmosBlocks.PURE_CHARGED_QUARTZ_BASE);
    public static final RegistryObject<Item> PURE_CHARGED_QUARTZ_BLOCK = fromBlock(CosmosBlocks.PURE_CHARGED_QUARTZ);

    public static final RegistryObject<Item> CHARGED_QUARTZ_FRAGMENT_BASE = fromBlock(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT_BASE);
    public static final RegistryObject<Item> CHARGED_QUARTZ_FRAGMENT = fromBlock(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT);
    public static final RegistryObject<Item> PURE_CHARGED_QUARTZ_FRAGMENT_BASE = fromBlock(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT_BASE);
    public static final RegistryObject<Item> PURE_CHARGED_QUARTZ_FRAGMENT = fromBlock(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT);

    public static final RegistryObject<Item> FLAG = ITEMS.register("flag", () -> new FlagItem(CosmosBlocks.FLAG.get(), new Item.Properties()));

    public static final RegistryObject<Item> GRAPHITE_BLOCK = fromBlock(CosmosBlocks.GRAPHITE_BLOCK);
    public static final RegistryObject<Item> CARBON_BLOCK = fromBlock(CosmosBlocks.CARBON_BLOCK);
    public static final RegistryObject<Item> IRON_RICH_DEEPSLATE = fromBlock(CosmosBlocks.IRON_RICH_DEEPSLATE);

    private static RegistryObject<Item> fromBlock(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static RegistryObject<Item> fromBlockCustomProperties(RegistryObject<Block> block, Item.Properties properties) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), properties));
    }
}