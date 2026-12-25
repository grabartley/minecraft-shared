package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StacksTest {

  private static ItemStack iron(final int count) {
    return new ItemStack(Items.IRON_NUGGET, count);
  }

  private static ItemStack gold(final int count) {
    return new ItemStack(Items.GOLD_NUGGET, count);
  }

  @Test
  @DisplayName("lists of stacks are the same when every stack matches in order and count")
  void sameLists() {
    assertTrue(Stacks.same(List.of(iron(2), gold(1)), List.of(iron(2), gold(1))));
    assertFalse(Stacks.same(List.of(iron(2), gold(1)), List.of(gold(1), iron(2))));
    assertFalse(Stacks.same(List.of(iron(2)), List.of(iron(3))));
    assertFalse(Stacks.same(List.of(iron(2)), List.of()));
    assertEquals(Stacks.hash(List.of(iron(2))), Stacks.hash(List.of(iron(2))));
  }

  @Test
  @DisplayName("maps of stacks are the same when every slot holds the same stack")
  void sameMaps() {
    assertTrue(Stacks.same(Map.of("a", iron(1)), Map.of("a", iron(1))));
    assertFalse(Stacks.same(Map.of("a", iron(1)), Map.of("b", iron(1))));
    assertFalse(Stacks.same(Map.of("a", iron(1)), Map.of("a", gold(1))));
    assertEquals(Stacks.hash(Map.of("a", iron(1))), Stacks.hash(Map.of("a", iron(1))));
  }

  @Test
  @DisplayName("copies drop empty stacks and never share a stack with the original")
  void copies() {
    final ItemStack original = iron(2);
    final List<ItemStack> copies = Stacks.copies(List.of(original, ItemStack.EMPTY));
    assertEquals(1, copies.size());
    original.increment(5);
    assertEquals(2, copies.getFirst().getCount());
  }

  @Test
  @DisplayName("count adds every stack")
  void count() {
    assertEquals(5, Stacks.count(List.of(iron(2), gold(3))));
    assertEquals(0, Stacks.count(List.of()));
  }

  @Test
  @DisplayName("a round pushed on a matching top grows it, and a different round starts a stack")
  void pushed() {
    final List<ItemStack> once = Stacks.pushed(List.of(), iron(1));
    final List<ItemStack> twice = Stacks.pushed(once, iron(1));
    final List<ItemStack> mixed = Stacks.pushed(twice, gold(1));
    assertTrue(Stacks.same(List.of(iron(2)), twice));
    assertTrue(Stacks.same(List.of(iron(2), gold(1)), mixed));
    assertTrue(Stacks.same(List.of(iron(1)), once));
  }

  @Test
  @DisplayName("popping takes the top round, last in first out")
  void popped() {
    final List<ItemStack> rounds = List.of(iron(2), gold(1));
    assertTrue(gold(1).getItem() == Stacks.top(rounds).getItem());
    assertEquals(1, Stacks.top(List.of(iron(5))).getCount());
    assertTrue(Stacks.same(List.of(iron(2)), Stacks.popped(rounds)));
    assertTrue(Stacks.same(List.of(iron(1)), Stacks.popped(List.of(iron(2)))));
    assertEquals(List.of(), Stacks.popped(List.of()));
    assertTrue(Stacks.top(List.of()).isEmpty());
  }

  @Test
  @DisplayName("a push past a full stack starts another one")
  void pushedPastFull() {
    final List<ItemStack> spilled = Stacks.pushed(List.of(iron(60)), iron(10));
    assertTrue(Stacks.same(List.of(iron(64), iron(6)), spilled));
  }

  @Test
  @DisplayName("a split keeps the top rounds and hands back the ones beneath, losing none")
  void splits() {
    final List<ItemStack> rounds = List.of(iron(5), gold(4));
    assertTrue(Stacks.same(List.of(iron(2), gold(4)), Stacks.topmost(rounds, 6)));
    assertTrue(Stacks.same(List.of(iron(3)), Stacks.beneath(rounds, 6)));
    assertTrue(Stacks.same(List.of(gold(3)), Stacks.topmost(rounds, 3)));
    assertTrue(Stacks.same(List.of(iron(5), gold(1)), Stacks.beneath(rounds, 3)));
    assertTrue(Stacks.same(rounds, Stacks.topmost(rounds, 20)));
    assertEquals(List.of(), Stacks.beneath(rounds, 20));
    assertEquals(List.of(), Stacks.topmost(rounds, 0));
  }
}
