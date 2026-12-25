package com.grahambartley.shared.menus.api;

import static com.grahambartley.shared.menus.TestRecipes.id;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.ArmorDyeRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RawShapedRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.collection.DefaultedList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StationRecipeTest {

  private static final StationGrid GRID = new StationGrid(1, 3, 3);
  private static final StationIngredient STICK = need(1, Items.STICK);
  private static final StationIngredient FLINT = need(12, Items.FLINT);
  private static final StationIngredient NONE = StationIngredient.NONE;
  private static final ItemStack ARROW = new ItemStack(Items.ARROW);

  private static List<Integer> filledCells(final StationRecipe recipe, final StationGrid grid) {
    final List<StationIngredient> cells = recipe.placedOn(grid).orElseThrow();
    return IntStream.range(0, cells.size())
        .filter(cell -> !cells.get(cell).isNone())
        .boxed()
        .toList();
  }

  @Test
  void aShapelessRecipeFillsTheGridFromItsFirstCell() {
    final StationRecipe recipe =
        StationRecipe.shapeless(id("arrow"), ARROW, List.of(FLINT, NONE, STICK));
    assertEquals(
        List.of(FLINT, STICK, NONE, NONE, NONE, NONE, NONE, NONE, NONE),
        recipe.placedOn(GRID).orElseThrow());
  }

  @Test
  void aShapedRecipeKeepsItsShapeAndGaps() {
    final StationRecipe recipe =
        StationRecipe.shaped(
            id("arrow"), ARROW, 2, 3, List.of(STICK, NONE, NONE, FLINT, STICK, NONE));
    assertEquals(List.of(0, 4, 6), filledCells(recipe, GRID));
  }

  @Test
  void aSmallShapedRecipeSitsInTheMiddle() {
    final StationRecipe recipe = StationRecipe.shaped(id("arrow"), ARROW, 1, 1, List.of(STICK));
    assertEquals(List.of(4), filledCells(recipe, GRID));
    assertEquals(List.of(1), filledCells(recipe, new StationGrid(0, 3, 1)));
  }

  @Test
  void aRecipeTooBigForTheGridHasNoPlaceOnIt() {
    final StationGrid small = new StationGrid(0, 2, 1);
    assertTrue(
        StationRecipe.shapeless(id("arrow"), ARROW, List.of(STICK, STICK, STICK))
            .placedOn(small)
            .isEmpty());
    assertTrue(
        StationRecipe.shaped(id("arrow"), ARROW, 1, 2, List.of(STICK, STICK))
            .placedOn(small)
            .isEmpty());
  }

  @Test
  void ingredientsLeaveOutTheGaps() {
    assertEquals(
        List.of(STICK, FLINT),
        StationRecipe.shaped(id("arrow"), ARROW, 3, 1, List.of(STICK, NONE, FLINT)).ingredients());
  }

  @Test
  void changingTheResultDoesNotChangeTheRecipe() {
    final StationRecipe recipe = StationRecipe.shapeless(id("arrow"), ARROW, List.of(STICK));
    recipe.result().setCount(40);
    assertEquals(1, recipe.result().getCount());
  }

  @Test
  void refusesARecipeThatMakesNoSense() {
    assertThrows(
        IllegalArgumentException.class,
        () -> StationRecipe.shapeless(id("arrow"), ARROW, List.of(NONE)));
    assertThrows(
        IllegalArgumentException.class,
        () -> StationRecipe.shaped(id("arrow"), ARROW, 2, 2, List.of(STICK)));
  }

  @Test
  void readsAShapedRecipeFromTheGame() {
    final ShapedRecipe torch =
        new ShapedRecipe(
            "",
            CraftingRecipeCategory.MISC,
            RawShapedRecipe.create(
                Map.of('c', Ingredient.ofItems(Items.COAL), 's', Ingredient.ofItems(Items.STICK)),
                "c ",
                " s"),
            new ItemStack(Items.TORCH, 4));
    final StationRecipe recipe =
        StationRecipe.of(new RecipeEntry<>(id("torch"), torch), DynamicRegistryManager.EMPTY)
            .orElseThrow();
    assertEquals(id("torch"), recipe.id());
    assertEquals(4, recipe.result().getCount());
    assertEquals(List.of(0, 4), filledCells(recipe, GRID));
  }

  @Test
  void readsAShapelessRecipeFromTheGame() {
    final ShapelessRecipe flintAndSteel =
        new ShapelessRecipe(
            "",
            CraftingRecipeCategory.EQUIPMENT,
            new ItemStack(Items.FLINT_AND_STEEL),
            DefaultedList.copyOf(
                Ingredient.EMPTY,
                Ingredient.ofItems(Items.IRON_INGOT),
                Ingredient.ofItems(Items.FLINT)));
    final StationRecipe recipe =
        StationRecipe.of(
                new RecipeEntry<>(id("lighter"), flintAndSteel), DynamicRegistryManager.EMPTY)
            .orElseThrow();
    assertEquals(List.of(0, 1), filledCells(recipe, GRID));
  }

  @Test
  void aGameRecipeThatDoesNotSayWhatItNeedsIsLeftOut() {
    final ArmorDyeRecipe dyeing = new ArmorDyeRecipe(CraftingRecipeCategory.MISC);
    assertTrue(
        StationRecipe.of(new RecipeEntry<>(id("dyeing"), dyeing), DynamicRegistryManager.EMPTY)
            .isEmpty());
  }
}
