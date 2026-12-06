package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.ship.SteelShip;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class CosmosTabs {

	public static final DeferredRegister<CreativeModeTab> REGISTRY =
			DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CosmosMod.MODID);
	public static final RegistryObject<CreativeModeTab> SPACE_ITEMS = REGISTRY.register("space_items",
			() -> CreativeModeTab.builder()
					.title(Component.translatable("item_group.cosmos.space_items"))
					.icon(() -> new ItemStack(SteelShip.STEEL.item().get()))
					.displayItems((parameters, tabData) -> {

						tabData.accept(CosmosItems.ROASTING_STICK.get());
						tabData.accept(CosmosItems.MARSHMALLOW.get());
						tabData.accept(CosmosItems.MARSHMALLOW_ON_A_STICK.get());

						tabData.accept(CosmosItems.STEEL_INGOT.get());

						tabData.accept(CosmosItems.RAW_TITANIUM.get());
						tabData.accept(CosmosItems.TITANIUM_INGOT.get());

						tabData.accept(CosmosItems.RAW_NICKEL.get());
						tabData.accept(CosmosItems.NICKEL_INGOT.get());

						tabData.accept(CosmosItems.CHARGED_QUARTZ.get());

						for (SteelBallType type : SteelBallType.values()) {
							tabData.accept(CosmosItems.STEEL_BALLS.get(type).get());
						}
						tabData.accept(CosmosItems.BLACKHOLE_GRENADE.get());
						tabData.accept(CosmosItems.BLAST_CHARGE.get());

						tabData.accept(SteelShip.STEEL.item().get());

						tabData.accept(CosmosItems.SPACE_SUIT_HELMET.get());
						tabData.accept(CosmosItems.SPACE_SUIT_CHESTPLATE.get());
						tabData.accept(CosmosItems.SPACE_SUIT_LEGGINGS.get());
						tabData.accept(CosmosItems.SPACE_SUIT_BOOTS.get());
					}).build());
	public static final RegistryObject<CreativeModeTab> SPACE_BLOCKS = REGISTRY.register("space_blocks",
			() -> CreativeModeTab.builder()
					.title(Component.translatable("item_group.cosmos.space_blocks"))
					.icon(() -> new ItemStack(CosmosBlocks.STEEL_BLOCK.get()))
					.displayItems((parameters, tabData) -> {

						tabData.accept(CosmosBlocks.ANORTHITE.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_DUST.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_RUBBLE.get().asItem());

						tabData.accept(CosmosBlocks.LUNAR_STONE.get().asItem());
						tabData.accept(CosmosBlocks.PACKED_LUNAR_STONE.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_LUNAR_STONE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_LUNAR_STONE.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_STONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_STONE_PILLAR.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_COBBLESTONE.get().asItem());

						tabData.accept(CosmosBlocks.CRUSHED_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.BASALT_SPIKE.get().asItem());

						tabData.accept(CosmosBlocks.BRECCIA.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_BRECCIA.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_BRECCIA.get().asItem());
						tabData.accept(CosmosBlocks.BRECCIA_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_BRECCIA_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.BRECCIA_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.LUNAR_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_LUNAR_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_LUNAR_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_REGOLITH_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_REGOLITH_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.DRY_ICE.get().asItem());
						tabData.accept(CosmosBlocks.MARTIAN_DUST.get().asItem());
						tabData.accept(CosmosBlocks.MARTIAN_CLAY.get().asItem());
						tabData.accept(CosmosBlocks.MARTIAN_DUST_LAYERS.get().asItem());

						tabData.accept(CosmosBlocks.MARTIAN_STONE.get().asItem());
						tabData.accept(CosmosBlocks.MARTIAN_COBBLESTONE.get().asItem());

						tabData.accept(CosmosBlocks.OCHRE_REGOLITH.get().asItem());

						tabData.accept(CosmosBlocks.RUSTED_TUFF.get().asItem());
						tabData.accept(CosmosBlocks.RUST_SHALE.get().asItem());

						tabData.accept(CosmosBlocks.REDSTONE_POWDER.get().asItem());
						tabData.accept(CosmosBlocks.RUBITITE.get().asItem());
						tabData.accept(CosmosBlocks.REDROCK.get().asItem());
						tabData.accept(CosmosBlocks.BLOODSLATE.get().asItem());
						tabData.accept(CosmosBlocks.REDSTONE_RICH_MARTIAN_COBBLESTONE.get().asItem());

						tabData.accept(CosmosBlocks.FERRIC_STONE.get().asItem());
						tabData.accept(CosmosBlocks.FERRIC_HUSK.get().asItem());

						tabData.accept(CosmosBlocks.MARTIAN_SCORIA.get().asItem());
						tabData.accept(CosmosBlocks.MARTIAN_GABBRO.get().asItem());

						tabData.accept(CosmosBlocks.HEMATITE.get().asItem());
						tabData.accept(CosmosBlocks.WEATHERED_HEMATITE.get().asItem());
						tabData.accept(CosmosBlocks.OXIDIZED_HEMATITE.get().asItem());

						tabData.accept(CosmosBlocks.SLAGSLATE.get().asItem());
						tabData.accept(CosmosBlocks.SLAGSLATE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.SLAGSLATE_TILES.get().asItem());
						tabData.accept(CosmosBlocks.FLAKING_SLAGSLATE.get().asItem());
						tabData.accept(CosmosBlocks.FROSTED_SLAGSLATE.get().asItem());

						tabData.accept(CosmosBlocks.UMBER_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.UMBER_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.UMBER_BASALT_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.JAGGED_SLAGSLATE.get().asItem());

						tabData.accept(CosmosBlocks.MARTIAN_SCULPTURE.get().asItem());

						tabData.accept(CosmosBlocks.PYROCLASTIC_STONE.get().asItem());
						tabData.accept(CosmosBlocks.SCORCHED_STONE.get().asItem());
						tabData.accept(CosmosBlocks.SEARED_STONE.get().asItem());

						tabData.accept(CosmosBlocks.ASHSTONE.get().asItem());
						tabData.accept(CosmosBlocks.ASH_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_ASHSTONE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_ASHSTONE.get().asItem());
						tabData.accept(CosmosBlocks.ASHSTONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_ASHSTONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.ASHSTONE_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.BLISTERSTONE.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_BLISTERSTONE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_BLISTERSTONE.get().asItem());
						tabData.accept(CosmosBlocks.BLISTERSTONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_BLISTERSTONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.BLISTERSTONE_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.VENUSIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_VENUSIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_VENUSIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.VENUSIAN_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_VENUSIAN_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.VENUSIAN_BASALT_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.SCORCHED_DUST.get().asItem());
						tabData.accept(CosmosBlocks.IRON_SLITSTONE.get().asItem());
						tabData.accept(CosmosBlocks.IRON_VEINSTONE.get().asItem());

						tabData.accept(CosmosBlocks.MERCURIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_MERCURIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_MERCURIAN_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_MERCURIAN_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_BASALT_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.MERCURIAN_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_MERCURIAN_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_MERCURIAN_REGOLITH.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_REGOLITH_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_MERCURIAN_REGOLITH_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_REGOLITH_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.MERCURIAN_STONE.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_MERCURIAN_STONE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_MERCURIAN_STONE.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_STONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_MERCURIAN_STONE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.MERCURIAN_STONE_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.VOLCANIC_SAND.get().asItem());

						tabData.accept(CosmosBlocks.FRACTURED_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_FRACTURED_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_FRACTURED_BASALT.get().asItem());
						tabData.accept(CosmosBlocks.FRACTURED_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.SHATTERED_BASALT_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.FRACTURED_BASALT_PILLAR.get().asItem());
						tabData.accept(CosmosBlocks.FRACTURED_BASALT_TILES.get().asItem());
						tabData.accept(CosmosBlocks.SHATTERED_BASALT_TILES.get().asItem());

						tabData.accept(CosmosBlocks.VOLCANIC_SANDSTONE.get().asItem());
						tabData.accept(CosmosBlocks.SMOOTH_VOLCANIC_SANDSTONE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_VOLCANIC_SANDSTONE.get().asItem());
						tabData.accept(CosmosBlocks.CUT_VOLCANIC_SANDSTONE.get().asItem());

						tabData.accept(CosmosBlocks.RED_SNOW.get().asItem());
						tabData.accept(CosmosBlocks.PACKED_RED_SNOW.get().asItem());

						tabData.accept(CosmosBlocks.BRASH_ICE.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_BRASH_ICE.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_BRASH_ICE.get().asItem());
						tabData.accept(CosmosBlocks.BRASH_ICE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_BRASH_ICE.get().asItem());
						tabData.accept(CosmosBlocks.CRACKED_BRASH_ICE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.BRASH_ICE_PILLAR.get().asItem());

						tabData.accept(CosmosBlocks.SOFT_ICE.get().asItem());
						tabData.accept(CosmosBlocks.SOFT_ICE_BRICKS.get().asItem());
						tabData.accept(CosmosBlocks.DENSE_ICE.get().asItem());
						tabData.accept(CosmosBlocks.SLEET_ICE.get().asItem());


						tabData.accept(CosmosBlocks.STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.CUT_STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.FOLDED_STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.GROOVED_STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.PITTED_STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.RIVETED_STEEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.STEEL_SCAFFOLDING.get().asItem());

						tabData.accept(CosmosBlocks.BLASTPROOF_GLASS.get().asItem());

						tabData.accept(CosmosBlocks.RAW_NICKEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.NICKEL_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.POLISHED_NICKEL.get().asItem());
						tabData.accept(CosmosBlocks.NICKEL_PLATING.get().asItem());
						tabData.accept(CosmosBlocks.NICKEL_TILES.get().asItem());
						tabData.accept(CosmosBlocks.CHISELED_NICKEL.get().asItem());
						tabData.accept(CosmosBlocks.NICKEL_SHIELDING.get().asItem());

						tabData.accept(CosmosBlocks.CHARGED_QUARTZ_BASE.get().asItem());
						tabData.accept(CosmosBlocks.CHARGED_QUARTZ.get().asItem());
						tabData.accept(CosmosBlocks.PURE_CHARGED_QUARTZ_BASE.get().asItem());
						tabData.accept(CosmosBlocks.PURE_CHARGED_QUARTZ.get().asItem());
						tabData.accept(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT_BASE.get().asItem());
						tabData.accept(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT.get().asItem());
						tabData.accept(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT_BASE.get().asItem());
						tabData.accept(CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT.get().asItem());
						tabData.accept(CosmosBlocks.FLAG.get().asItem());

						tabData.accept(CosmosBlocks.GRAPHITE_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.CARBON_BLOCK.get().asItem());
						tabData.accept(CosmosBlocks.IRON_RICH_DEEPSLATE.get().asItem());

						tabData.accept(CosmosBlocks.LUNAR_IRON_ORE.get().asItem());
						tabData.accept(CosmosBlocks.BASALT_IRON_ORE.get().asItem());
						tabData.accept(CosmosBlocks.LUNAR_GOLD_ORE.get().asItem());
						tabData.accept(CosmosBlocks.BASALT_GOLD_ORE.get().asItem());
						tabData.accept(CosmosBlocks.BASALT_TITANIUM_ORE.get().asItem());

						tabData.accept(CosmosBlocks.SLAGSLATE_IRON_ORE.get().asItem());
						tabData.accept(CosmosBlocks.SLAGSLATE_TITANIUM_ORE.get().asItem());
						tabData.accept(CosmosBlocks.SLAGSLATE_NICKEL_ORE.get().asItem());

						tabData.accept(CosmosBlocks.UMBER_IRON_ORE.get().asItem());
						tabData.accept(CosmosBlocks.UMBER_TITANIUM_ORE.get().asItem());
						tabData.accept(CosmosBlocks.UMBER_NICKEL_ORE.get().asItem());

					}).withTabsBefore(SPACE_ITEMS.getId()).build());
}