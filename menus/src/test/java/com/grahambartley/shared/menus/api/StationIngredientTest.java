package com.grahambartley.shared.menus.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StationIngredientTest {

  @Test
  void oneNeedsASingleItem() {
    final StationIngredient stick = StationIngredient.one(Ingredient.ofItems(Items.STICK));
    assertEquals(1, stick.count());
    assertFalse(stick.isNone());
  }

  @Test
  void anEmptyIngredientIsAGap() {
    assertSame(StationIngredient.NONE, StationIngredient.one(Ingredient.EMPTY));
    assertTrue(StationIngredient.NONE.isNone());
  }

  @Test
  void refusesToNeedNothing() {
    final Ingredient stick = Ingredient.ofItems(Items.STICK);
    assertThrows(IllegalArgumentException.class, () -> new StationIngredient(stick, 0));
  }
}
