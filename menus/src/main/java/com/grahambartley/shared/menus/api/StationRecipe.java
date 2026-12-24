package com.grahambartley.shared.menus.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;

public final class StationRecipe {

  private static final int NO_SHAPE = 0;

  private final Identifier id;
  private final ItemStack result;
  private final List<StationIngredient> pattern;
  private final int width;
  private final int height;

  private StationRecipe(
      final Identifier id,
      final ItemStack result,
      final List<StationIngredient> pattern,
      final int width,
      final int height) {
    this.id = Objects.requireNonNull(id, "id");
    this.result = result.copy();
    this.pattern = List.copyOf(pattern);
    this.width = width;
    this.height = height;
    if (ingredients().isEmpty()) {
      throw new IllegalArgumentException("The recipe " + id + " has no ingredients");
    }
  }

  public static StationRecipe shapeless(
      final Identifier id, final ItemStack result, final List<StationIngredient> ingredients) {
    return new StationRecipe(id, result, withoutGaps(ingredients), NO_SHAPE, NO_SHAPE);
  }

  public static StationRecipe shaped(
      final Identifier id,
      final ItemStack result,
      final int width,
      final int height,
      final List<StationIngredient> pattern) {
    if (width < 1 || height < 1 || pattern.size() != width * height) {
      throw new IllegalArgumentException(
          "The recipe %s is %d by %d but has %d places"
              .formatted(id, width, height, pattern.size()));
    }
    return new StationRecipe(id, result, pattern, width, height);
  }

  public static Optional<StationRecipe> of(
      final RecipeEntry<?> entry, final RegistryWrapper.WrapperLookup registries) {
    final ItemStack result = entry.value().getResult(registries);
    final List<StationIngredient> ingredients =
        entry.value().getIngredients().stream().map(StationIngredient::one).toList();
    if (ingredients.stream().allMatch(StationIngredient::isNone)) {
      return Optional.empty();
    }
    return Optional.of(
        entry.value() instanceof ShapedRecipe shaped
            ? shaped(entry.id(), result, shaped.getWidth(), shaped.getHeight(), ingredients)
            : shapeless(entry.id(), result, ingredients));
  }

  public Identifier id() {
    return id;
  }

  public ItemStack result() {
    return result.copy();
  }

  public List<StationIngredient> ingredients() {
    return withoutGaps(pattern);
  }

  public Optional<List<StationIngredient>> placedOn(final StationGrid grid) {
    final List<StationIngredient> cells =
        new ArrayList<>(Collections.nCopies(grid.size(), StationIngredient.NONE));
    if (width == NO_SHAPE) {
      if (pattern.size() > grid.size()) {
        return Optional.empty();
      }
      for (int index = 0; index < pattern.size(); index++) {
        cells.set(index, pattern.get(index));
      }
      return Optional.of(List.copyOf(cells));
    }
    if (width > grid.width() || height > grid.height()) {
      return Optional.empty();
    }
    final int left = (grid.width() - width) / 2;
    final int top = (grid.height() - height) / 2;
    for (int index = 0; index < pattern.size(); index++) {
      final int cell = (top + index / width) * grid.width() + left + index % width;
      cells.set(cell, pattern.get(index));
    }
    return Optional.of(List.copyOf(cells));
  }

  private static List<StationIngredient> withoutGaps(final List<StationIngredient> pattern) {
    return pattern.stream().filter(ingredient -> !ingredient.isNone()).toList();
  }
}
