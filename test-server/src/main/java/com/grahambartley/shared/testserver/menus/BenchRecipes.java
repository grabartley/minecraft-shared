package com.grahambartley.shared.testserver.menus;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.item.Item;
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

  public static final StationRecipe ARROW_BUNDLE = bundle("arrow_bundle", Items.ARROW);
  public static final StationRecipe SPECTRAL_BUNDLE =
      bundle("spectral_arrow_bundle", Items.SPECTRAL_ARROW);

  private static final List<StationRecipe> BUNDLES = List.of(ARROW_BUNDLE, SPECTRAL_BUNDLE);

  private BenchRecipes() {}

  private static StationRecipe bundle(final String name, final Item arrow) {
    return StationRecipe.shapeless(
        Identifier.of("gb_test_server", name),
        new ItemStack(arrow, 64),
        List.of(
            new StationIngredient(Ingredient.ofItems(Items.FLINT), 16),
            StationIngredient.one(Ingredient.ofItems(Items.STICK)),
            StationIngredient.one(Ingredient.ofItems(Items.FEATHER))));
  }

  static List<StationRecipe> all(final World world) {
    return Stream.concat(
            BUNDLES.stream(),
            world.getRecipeManager().listAllOfType(RecipeType.CRAFTING).stream()
                .filter(entry -> !entry.value().isIgnoredInRecipeBook())
                .sorted(Comparator.comparing(RecipeEntry::id))
                .flatMap(entry -> StationRecipe.of(entry, world.getRegistryManager()).stream()))
        .toList();
  }

  public static boolean isBundle(final StationRecipe recipe) {
    return BUNDLES.contains(recipe);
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

  static Optional<List<Integer>> bundleCost(final List<ItemStack> grid) {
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
