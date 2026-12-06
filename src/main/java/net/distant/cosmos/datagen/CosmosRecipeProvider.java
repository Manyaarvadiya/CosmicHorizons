package net.distant.cosmos.datagen;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.distant.cosmos.core.registry.CosmosItems;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.conditions.IConditionBuilder;

import java.util.List;
import java.util.function.Consumer;

public class CosmosRecipeProvider extends RecipeProvider implements IConditionBuilder {

    // smeltables
    private static final List<ItemLike> STEEL_SMELTABLES = List.of(Items.IRON_INGOT);
    private static final List<ItemLike> IRON_EXTRA_SMELTABLES = List.of(CosmosBlocks.LUNAR_IRON_ORE.get(), CosmosBlocks.BASALT_IRON_ORE.get(), CosmosBlocks.UMBER_IRON_ORE.get(), CosmosBlocks.SLAGSLATE_IRON_ORE.get());
    private static final List<ItemLike> GOLD_EXTRA_SMELTABLES = List.of(CosmosBlocks.LUNAR_GOLD_ORE.get(), CosmosBlocks.BASALT_GOLD_ORE.get());
    private static final List<ItemLike> TITANIUM_SMELTABLES = List.of(CosmosItems.RAW_TITANIUM.get(), CosmosBlocks.BASALT_TITANIUM_ORE.get(), CosmosBlocks.UMBER_TITANIUM_ORE.get(), CosmosBlocks.SLAGSLATE_TITANIUM_ORE.get());
    private static final List<ItemLike> NICKEL_SMELTABLES = List.of(CosmosItems.RAW_NICKEL.get(), CosmosBlocks.UMBER_NICKEL_ORE.get(), CosmosBlocks.SLAGSLATE_NICKEL_ORE.get());

    private static final List<ItemLike> PURE_CHARGED_QUARTZ_SMELTABLES = List.of(CosmosBlocks.CHARGED_QUARTZ.get());
    private static final List<ItemLike> PURE_CHARGED_QUARTZ_FRAGMENT_SMELTABLES = List.of(CosmosBlocks.CHARGED_QUARTZ_FRAGMENT.get());

    // stonecutting variants
    private static final List<ItemLike> STEEL_VARIANTS = List.of(
            CosmosBlocks.CUT_STEEL_BLOCK.get(),
            CosmosBlocks.FOLDED_STEEL_BLOCK.get(),
            CosmosBlocks.GROOVED_STEEL_BLOCK.get(),
            CosmosBlocks.PITTED_STEEL_BLOCK.get(),
            CosmosBlocks.RIVETED_STEEL_BLOCK.get());

    private static final List<ItemLike> NICKEL_VARIANTS = List.of(
            CosmosBlocks.NICKEL_PLATING.get(),
            CosmosBlocks.POLISHED_NICKEL.get(),
            CosmosBlocks.NICKEL_TILES.get(),
            CosmosBlocks.CHISELED_NICKEL.get());

    private static final List<ItemLike> LUNAR_STONE_VARIANTS = List.of(
            CosmosBlocks.LUNAR_STONE.get(),
            CosmosBlocks.PACKED_LUNAR_STONE.get(),
            CosmosBlocks.POLISHED_LUNAR_STONE.get(),
            CosmosBlocks.CHISELED_LUNAR_STONE.get(),
            CosmosBlocks.LUNAR_STONE_BRICKS.get(),
            CosmosBlocks.CRACKED_LUNAR_STONE_BRICKS.get(),
            CosmosBlocks.LUNAR_STONE_PILLAR.get());

    private static final List<ItemLike> BRECCIA_VARIANTS = List.of(
            CosmosBlocks.BRECCIA.get(),
            CosmosBlocks.POLISHED_BRECCIA.get(),
            CosmosBlocks.CHISELED_BRECCIA.get(),
            CosmosBlocks.BRECCIA_BRICKS.get(),
            CosmosBlocks.CRACKED_BRECCIA_BRICKS.get(),
            CosmosBlocks.BRECCIA_PILLAR.get());

    private static final List<ItemLike> LUNAR_REGOLITH_VARIANTS = List.of(
            CosmosBlocks.LUNAR_REGOLITH.get(),
            CosmosBlocks.POLISHED_LUNAR_REGOLITH.get(),
            CosmosBlocks.CHISELED_LUNAR_REGOLITH.get(),
            CosmosBlocks.LUNAR_REGOLITH_BRICKS.get(),
            CosmosBlocks.CRACKED_LUNAR_REGOLITH_BRICKS.get(),
            CosmosBlocks.LUNAR_REGOLITH_PILLAR.get());

    private static final List<ItemLike> SLAGSLATE_VARIANTS = List.of(
            CosmosBlocks.SLAGSLATE.get(),
            CosmosBlocks.SLAGSLATE_BRICKS.get(),
            CosmosBlocks.SLAGSLATE_TILES.get());

    private static final List<ItemLike> UMBER_BASALT_VARIANTS = List.of(
            CosmosBlocks.UMBER_BASALT.get(),
            CosmosBlocks.UMBER_BASALT_BRICKS.get(),
            CosmosBlocks.UMBER_BASALT_PILLAR.get());

    public CosmosRecipeProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> writer) {
        // steel balls
        steelBall(writer, SteelBallType.WHITE, Items.WHITE_STAINED_GLASS);
        steelBall(writer, SteelBallType.RED, Items.RED_STAINED_GLASS);
        steelBall(writer, SteelBallType.ORANGE, Items.ORANGE_STAINED_GLASS);
        steelBall(writer, SteelBallType.YELLOW, Items.YELLOW_STAINED_GLASS);
        steelBall(writer, SteelBallType.GREEN, Items.LIME_STAINED_GLASS);
        steelBall(writer, SteelBallType.CYAN, Items.CYAN_STAINED_GLASS);

        // smelting
        oreSmelting(writer, STEEL_SMELTABLES, RecipeCategory.MISC, CosmosItems.STEEL_INGOT.get(), 0.7f, 200, "steel");
        oreBlasting(writer, STEEL_SMELTABLES, RecipeCategory.MISC, CosmosItems.STEEL_INGOT.get(), 0.7f, 100, "steel");

        oreSmelting(writer, IRON_EXTRA_SMELTABLES, RecipeCategory.MISC, Items.RAW_IRON, 0.7f, 200, "iron");
        oreBlasting(writer, IRON_EXTRA_SMELTABLES, RecipeCategory.MISC, Items.RAW_IRON, 0.7f, 100, "iron");

        oreSmelting(writer, GOLD_EXTRA_SMELTABLES, RecipeCategory.MISC, Items.RAW_GOLD, 1.0f, 200, "gold");
        oreBlasting(writer, GOLD_EXTRA_SMELTABLES, RecipeCategory.MISC, Items.RAW_GOLD, 1.0f, 100, "gold");

        oreSmelting(writer, TITANIUM_SMELTABLES, RecipeCategory.MISC, CosmosItems.TITANIUM_INGOT.get(), 2f, 400, "titanium");
        oreBlasting(writer, TITANIUM_SMELTABLES, RecipeCategory.MISC, CosmosItems.TITANIUM_INGOT.get(), 2f, 200, "titanium");

        oreSmelting(writer, NICKEL_SMELTABLES, RecipeCategory.MISC, CosmosItems.NICKEL_INGOT.get(), 3f, 800, "nickel");
        oreBlasting(writer, NICKEL_SMELTABLES, RecipeCategory.MISC, CosmosItems.NICKEL_INGOT.get(), 3f, 400, "nickel");

        oreSmelting(writer, PURE_CHARGED_QUARTZ_SMELTABLES, RecipeCategory.MISC, CosmosBlocks.PURE_CHARGED_QUARTZ.get(), 0.4f, 240, "charged_quartz");
        oreBlasting(writer, PURE_CHARGED_QUARTZ_SMELTABLES, RecipeCategory.MISC, CosmosBlocks.PURE_CHARGED_QUARTZ.get(), 0.4f, 120, "charged_quartz");

        oreSmelting(writer, PURE_CHARGED_QUARTZ_FRAGMENT_SMELTABLES, RecipeCategory.MISC, CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT.get(), 0.1f, 60, "charged_quartz");
        oreBlasting(writer, PURE_CHARGED_QUARTZ_FRAGMENT_SMELTABLES, RecipeCategory.MISC, CosmosBlocks.PURE_CHARGED_QUARTZ_FRAGMENT.get(), 0.1f, 30, "charged_quartz");

        // storage blocks
        storage(writer, CosmosBlocks.STEEL_BLOCK.get(), CosmosItems.STEEL_INGOT.get());
        storage(writer, CosmosBlocks.RAW_NICKEL_BLOCK.get(), CosmosItems.RAW_NICKEL.get());
        storage(writer, CosmosBlocks.NICKEL_BLOCK.get(), CosmosItems.NICKEL_INGOT.get());

        // glass
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, CosmosBlocks.BLASTPROOF_GLASS.get(), 4)
                .pattern("SSS")
                .pattern("SGS")
                .pattern("SSS")
                .define('S', CosmosItems.STEEL_INGOT.get())
                .define('G', Items.GLASS)
                .unlockedBy(getHasName(CosmosItems.STEEL_INGOT.get()), has(CosmosItems.STEEL_INGOT.get()))
                .save(writer);

        // charged quartz
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CosmosBlocks.CHARGED_QUARTZ.get())
                .pattern("QQ")
                .pattern("QQ")
                .define('Q', CosmosItems.CHARGED_QUARTZ.get())
                .unlockedBy(getHasName(CosmosItems.CHARGED_QUARTZ.get()), has(CosmosItems.CHARGED_QUARTZ.get()))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CosmosBlocks.CHARGED_QUARTZ_FRAGMENT.get())
                .pattern("Q")
                .pattern("Q")
                .define('Q', CosmosItems.CHARGED_QUARTZ.get())
                .unlockedBy(getHasName(CosmosItems.CHARGED_QUARTZ.get()), has(CosmosItems.CHARGED_QUARTZ.get()))
                .save(writer);

        // stonecutting
        stonecuttingFrom(writer, CosmosBlocks.STEEL_BLOCK.get(), STEEL_VARIANTS, 8);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, STEEL_VARIANTS);
        stonecutting(writer, RecipeCategory.BUILDING_BLOCKS, CosmosBlocks.STEEL_SCAFFOLDING.get(), CosmosBlocks.CUT_STEEL_BLOCK.get(), 4);

        stonecuttingFrom(writer, CosmosBlocks.NICKEL_BLOCK.get(), NICKEL_VARIANTS, 8);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, NICKEL_VARIANTS);

        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, LUNAR_STONE_VARIANTS);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, BRECCIA_VARIANTS);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, LUNAR_REGOLITH_VARIANTS);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, SLAGSLATE_VARIANTS);
        stonecuttingSet(writer, RecipeCategory.BUILDING_BLOCKS, UMBER_BASALT_VARIANTS);
    }

    private static void steelBall(Consumer<FinishedRecipe> writer, SteelBallType type, ItemLike glass) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CosmosItems.STEEL_BALLS.get(type).get())
                .pattern("SSS")
                .pattern("GLG")
                .pattern("SSS")
                .define('S', CosmosItems.STEEL_INGOT.get())
                .define('G', glass)
                .define('L', Items.GLOWSTONE)
                .unlockedBy(getHasName(CosmosItems.STEEL_INGOT.get()), has(CosmosItems.STEEL_INGOT.get()))
                .save(writer);
    }

    // 9 items to a block and back
    private static void storage(Consumer<FinishedRecipe> writer, ItemLike block, ItemLike item) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, block)
                .pattern("III")
                .pattern("III")
                .pattern("III")
                .define('I', item)
                .unlockedBy(getHasName(item), has(item))
                .save(writer);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, item, 9)
                .requires(block)
                .unlockedBy(getHasName(block), has(block))
                .save(writer);
    }

    protected static void oreSmelting(Consumer<FinishedRecipe> writer, List<ItemLike> ingredients, RecipeCategory category, ItemLike result, float experience, int cookingTime, String group) {
        oreCooking(writer, RecipeSerializer.SMELTING_RECIPE, ingredients, category, result, experience, cookingTime, group, "_from_smelting");
    }

    protected static void oreBlasting(Consumer<FinishedRecipe> writer, List<ItemLike> ingredients, RecipeCategory category, ItemLike result, float experience, int cookingTime, String group) {
        oreCooking(writer, RecipeSerializer.BLASTING_RECIPE, ingredients, category, result, experience, cookingTime, group, "_from_blasting");
    }

    protected static void oreCooking(Consumer<FinishedRecipe> writer, RecipeSerializer<? extends AbstractCookingRecipe> serializer, List<ItemLike> ingredients, RecipeCategory category, ItemLike result, float experience, int cookingTime, String group, String recipeName) {
        for (ItemLike ingredient : ingredients) {
            SimpleCookingRecipeBuilder.generic(Ingredient.of(ingredient), category, result, experience, cookingTime, serializer)
                    .group(group)
                    .unlockedBy(getHasName(ingredient), has(ingredient))
                    .save(writer, CosmosMod.MODID + ":" + getItemName(result) + recipeName + "_" + getItemName(ingredient));
        }
    }

    private static void stonecutting(Consumer<FinishedRecipe> writer, RecipeCategory category, ItemLike result, ItemLike ingredient, int count) {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(ingredient), category, result, count)
                .unlockedBy(getHasName(ingredient), has(ingredient))
                .save(writer, CosmosMod.MODID + ":" + getItemName(result) + "_from_stonecutting");
    }

    // base block into every variant
    private static void stonecuttingFrom(Consumer<FinishedRecipe> writer, ItemLike ingredient, List<ItemLike> results, int count) {
        for (ItemLike result : results) {
            stonecutting(writer, RecipeCategory.BUILDING_BLOCKS, result, ingredient, count);
        }
    }

    // every variant into every other variant
    private static void stonecuttingSet(Consumer<FinishedRecipe> writer, RecipeCategory category, List<ItemLike> blocks) {
        for (ItemLike from : blocks) {
            for (ItemLike to : blocks) {
                if (from == to) continue;
                SingleItemRecipeBuilder.stonecutting(Ingredient.of(from), category, to, 1)
                        .unlockedBy(getHasName(from), has(from))
                        .save(writer, CosmosMod.MODID + ":" + getItemName(to) + "_from_stonecutting_" + getItemName(from));
            }
        }
    }
}