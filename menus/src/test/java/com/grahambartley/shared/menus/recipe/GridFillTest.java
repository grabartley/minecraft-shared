package com.grahambartley.shared.menus.recipe;

import static com.grahambartley.shared.menus.TestRecipes.described;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static com.grahambartley.shared.menus.TestRecipes.stacks;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GridFillTest {

  private static final RecipeFit.CellRoom FULL_STACKS = (cell, stack) -> stack.getMaxCount();
  private static final List<StationIngredient> TORCH =
      List.of(need(1, Items.COAL), need(1, Items.STICK));
  private static final List<ItemStack> EMPTY_GRID = stacks(ItemStack.EMPTY, ItemStack.EMPTY);

  private static Optional<GridFill> plan(
      final List<ItemStack> inventory, final List<ItemStack> grid, final boolean asManyAsFit) {
    return GridFill.plan(inventory, grid, TORCH, FULL_STACKS, asManyAsFit);
  }

  private static ItemStack coal(final int count) {
    return new ItemStack(Items.COAL, count);
  }

  private static ItemStack sticks(final int count) {
    return new ItemStack(Items.STICK, count);
  }

  @Test
  void aClickMovesOneSet() {
    final GridFill fill = plan(stacks(coal(3), sticks(1)), EMPTY_GRID, false).orElseThrow();
    assertEquals(List.of("1 minecraft:coal", "1 minecraft:stick"), described(fill.grid()));
    assertEquals(List.of("2 minecraft:coal", "0 minecraft:air"), described(fill.inventory()));
  }

  @Test
  void aShiftClickMovesAsManySetsAsFit() {
    final GridFill fill = plan(stacks(coal(3), sticks(9)), EMPTY_GRID, true).orElseThrow();
    assertEquals(List.of("3 minecraft:coal", "3 minecraft:stick"), described(fill.grid()));
  }

  @Test
  void whatWasInTheGridGoesBackFirstAndCanBeUsedAgain() {
    final GridFill fill =
        plan(stacks(sticks(5), ItemStack.EMPTY), stacks(sticks(2), coal(1)), false).orElseThrow();
    assertEquals(List.of("6 minecraft:stick", "0 minecraft:air"), described(fill.inventory()));
    assertEquals(List.of("1 minecraft:coal", "1 minecraft:stick"), described(fill.grid()));
  }

  @Test
  void aDamagedItemInTheGridGoesBackAsItWas() {
    final ItemStack worn = new ItemStack(Items.BOW);
    worn.setDamage(5);
    final GridFill fill =
        plan(stacks(coal(1), sticks(1), ItemStack.EMPTY), stacks(worn, ItemStack.EMPTY), false)
            .orElseThrow();
    assertTrue(ItemStack.areEqual(worn, fill.inventory().get(2)));
  }

  @Test
  void nothingMovesWhenTheGridDoesNotFitBack() {
    final List<ItemStack> inventory = stacks(coal(64), sticks(3));
    final List<ItemStack> grid = stacks(new ItemStack(Items.DIAMOND), ItemStack.EMPTY);
    assertTrue(plan(inventory, grid, false).isEmpty());
    assertEquals(List.of("64 minecraft:coal", "3 minecraft:stick"), described(inventory));
    assertEquals(List.of("1 minecraft:diamond", "0 minecraft:air"), described(grid));
  }

  @Test
  void nothingMovesWhenAnItemIsMissing() {
    assertTrue(plan(stacks(coal(64)), stacks(coal(2), ItemStack.EMPTY), true).isEmpty());
  }

  static IntStream seeds() {
    return IntStream.range(0, 300);
  }

  @ParameterizedTest
  @MethodSource("seeds")
  void noItemIsEverMadeOrLost(final int seed) {
    final Random random = new Random(seed);
    final List<ItemStack> inventory = random(random, 6);
    final List<ItemStack> grid = random(random, 2);
    final Map<String, Integer> before = totals(inventory, grid);

    plan(inventory, grid, random.nextBoolean())
        .ifPresent(
            fill -> {
              assertEquals(before, totals(fill.inventory(), fill.grid()));
              Stream.concat(fill.inventory().stream(), fill.grid().stream())
                  .forEach(stack -> assertTrue(stack.getCount() <= stack.getMaxCount()));
            });
    assertEquals(before, totals(inventory, grid));
  }

  private static List<ItemStack> random(final Random random, final int slots) {
    final List<Item> items =
        List.of(Items.COAL, Items.STICK, Items.ENDER_PEARL, Items.BOW, Items.AIR);
    final List<ItemStack> stacks = new ArrayList<>();
    for (int slot = 0; slot < slots; slot++) {
      final ItemStack stack = new ItemStack(items.get(random.nextInt(items.size())));
      if (!stack.isEmpty()) {
        stack.setCount(1 + random.nextInt(stack.getMaxCount()));
      }
      stacks.add(stack);
    }
    return stacks;
  }

  private static Map<String, Integer> totals(
      final List<ItemStack> inventory, final List<ItemStack> grid) {
    final Map<String, Integer> totals = new TreeMap<>();
    Stream.concat(inventory.stream(), grid.stream())
        .filter(stack -> !stack.isEmpty())
        .forEach(stack -> totals.merge(stack.getItem().toString(), stack.getCount(), Integer::sum));
    return totals;
  }
}
