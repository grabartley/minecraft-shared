package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationIngredient;
import net.minecraft.item.ItemStack;

final class IngredientTurns {

  private static final float TICKS_EACH = 30.0f;

  private float ticks;

  void pass(final float delta) {
    ticks += delta;
  }

  ItemStack shown(final StationIngredient ingredient) {
    final ItemStack[] options = ingredient.items().getMatchingStacks();
    return options.length == 0
        ? ItemStack.EMPTY
        : options[(int) (ticks / TICKS_EACH) % options.length].copyWithCount(ingredient.count());
  }
}
