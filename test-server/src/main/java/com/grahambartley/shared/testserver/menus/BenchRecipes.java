package com.grahambartley.shared.testserver.menus;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class BenchRecipes {

  public static final StationRecipe ARROW_BUNDLE =
      StationRecipe.shapeless(
          Identifier.of("gb_test_server", "arrow_bundle"),
          new ItemStack(Items.ARROW, 64),
          List.of(
              new StationIngredient(Ingredient.ofItems(Items.FLINT), 16),
              StationIngredient.one(Ingredient.ofItems(Items.STICK)),
              StationIngredient.one(Ingredient.ofItems(Items.FEATHER))));

  private BenchRecipes() {}

  static List<StationRecipe> all(final World world) {
    return Stream.concat(
            Stream.of(ARROW_BUNDLE),
            world.getRecipeManager().listAllOfType(RecipeType.CRAFTING).stream()
                .filter(entry -> !entry.value().isIgnoredInRecipeBook())
                .sorted(Comparator.comparing(RecipeEntry::id))
                .map(entry -> StationRecipe.of(entry, world.getRegistryManager())))
        .toList();
  }

  public static boolean isIn(
      final World world, final StationRecipe recipe, final CraftingRecipeCategory category) {
    return world
        .getRecipeManager()
        .get(recipe.id())
        .filter(entry -> entry.value() instanceof CraftingRecipe)
        .map(entry -> ((CraftingRecipe) entry.value()).getCategory() == category)
        .orElse(false);
  }

  static Optional<List<Integer>> arrowBundleCost(final List<ItemStack> grid) {
    final List<StationIngredient> wanted = new ArrayList<>(ARROW_BUNDLE.ingredients());
    final List<Integer> cost = new ArrayList<>();
    for (final ItemStack stack : grid) {
      final Optional<StationIngredient> match =
          wanted.stream()
              .filter(need -> need.items().test(stack) && stack.getCount() >= need.count())
              .findFirst();
      if (!stack.isEmpty() && match.isEmpty()) {
        return Optional.empty();
      }
      match.ifPresent(wanted::remove);
      cost.add(match.map(StationIngredient::count).orElse(0));
    }
    return wanted.isEmpty() ? Optional.of(cost) : Optional.empty();
  }
}
