package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.need;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.TestStation;
import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.recipe.StationSlots;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GhostRecipeTest {

  private final TestStation station = new TestStation();
  private final Slot outside = station.getSlot(0);
  private final Slot first = station.getSlot(1);
  private final Slot second = station.getSlot(2);
  private final GhostRecipe ghosts =
      new GhostRecipe(StationSlots.of(station, TestStation.GRID), new IngredientTurns());

  @BeforeEach
  void showFlint() {
    ghosts.show(List.of(need(12, Items.FLINT), StationIngredient.NONE));
  }

  @Test
  void aGhostShowsWhatItsCellNeeds() {
    final ItemStack ghost = ghosts.in(first).orElseThrow();
    assertTrue(ghost.isOf(Items.FLINT));
    assertEquals(12, ghost.getCount());
    assertTrue(ghosts.in(second).isEmpty());
    assertTrue(ghosts.in(outside).isEmpty());
  }

  @Test
  void aRealItemHidesTheGhost() {
    first.setStack(new ItemStack(Items.DIAMOND));
    assertTrue(ghosts.in(first).isEmpty());
  }

  @Test
  void clearingTakesEveryGhostAway() {
    ghosts.clear();
    assertTrue(ghosts.in(first).isEmpty());
  }

  @Test
  void knowsWhichSlotsAreInTheGrid() {
    assertTrue(ghosts.isGridSlot(first));
    assertFalse(ghosts.isGridSlot(outside));
  }
}
