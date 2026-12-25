package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.need;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class IngredientTurnsTest {

  private final IngredientTurns turns = new IngredientTurns();

  private Item shown(final Item... items) {
    return turns.shown(need(1, items)).getItem();
  }

  @Test
  void showsEachItemInTurnAndStartsAgain() {
    assertEquals(Items.COAL, shown(Items.COAL, Items.CHARCOAL));
    turns.pass(29.0f);
    assertEquals(Items.COAL, shown(Items.COAL, Items.CHARCOAL));
    turns.pass(1.0f);
    assertEquals(Items.CHARCOAL, shown(Items.COAL, Items.CHARCOAL));
    turns.pass(30.0f);
    assertEquals(Items.COAL, shown(Items.COAL, Items.CHARCOAL));
  }

  @Test
  void showsHowManyAreNeeded() {
    assertEquals(12, turns.shown(need(12, Items.FLINT)).getCount());
  }

  @Test
  void aGapShowsNothing() {
    assertTrue(turns.shown(StationIngredient.NONE).isEmpty());
  }
}
