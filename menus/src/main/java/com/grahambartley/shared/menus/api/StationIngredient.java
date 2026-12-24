package com.grahambartley.shared.menus.api;

import java.util.Objects;
import net.minecraft.recipe.Ingredient;

public record StationIngredient(Ingredient items, int count) {

  public static final StationIngredient NONE = new StationIngredient(Ingredient.EMPTY, 1);

  public StationIngredient {
    Objects.requireNonNull(items, "items");
    if (count < 1) {
      throw new IllegalArgumentException("An ingredient cannot need " + count + " items");
    }
  }

  public static StationIngredient one(final Ingredient items) {
    return items == Ingredient.EMPTY ? NONE : new StationIngredient(items, 1);
  }

  public boolean isNone() {
    return items == Ingredient.EMPTY;
  }
}
