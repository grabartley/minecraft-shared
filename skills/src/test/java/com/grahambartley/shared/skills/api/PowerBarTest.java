package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarTest {

  @Test
  @DisplayName("Slots are set, cleared and found")
  void slots() {
    final PowerBar bar = PowerBar.EMPTY.with(0, id("a")).with(4, id("b"));
    assertEquals(Optional.of(id("a")), bar.get(0));
    assertEquals(Optional.of(id("b")), bar.get(4));
    assertEquals(PowerBar.EMPTY.with(4, id("b")), bar.cleared(0));
    assertEquals(PowerBar.EMPTY.with(0, id("a")), bar.without(id("b")));
    assertEquals(PowerBar.SLOTS, bar.slots().size());
  }

  @Test
  @DisplayName("A bar is saved as one text per slot and read back the same")
  void saved() {
    final PowerBar bar = PowerBar.EMPTY.with(1, id("a"));
    assertEquals(
        "[\"\",\"test:a\",\"\",\"\",\"\"]",
        PowerBar.CODEC.encodeStart(JsonOps.INSTANCE, bar).getOrThrow().toString());
    assertEquals(bar, parse(PowerBar.CODEC, "['','test:a','','','']"));
  }

  @Test
  @DisplayName("A bar with missing, extra or broken slots still loads")
  void oddSaves() {
    assertEquals(PowerBar.EMPTY.with(0, id("a")), parse(PowerBar.CODEC, "['test:a']"));
    assertEquals(PowerBar.EMPTY, parse(PowerBar.CODEC, "['Not An Id','','','','','test:a']"));
    assertEquals(List.of(), PowerBar.EMPTY.slots().stream().flatMap(Optional::stream).toList());
  }

  @Test
  @DisplayName("A power fills the first empty slot in the order, and none when the bar is full")
  void fills() {
    PowerBar bar = PowerBar.EMPTY;
    for (final String power : List.of("a", "b", "c", "d", "e", "f")) {
      bar = bar.filled(PowerBar.DEFAULT_ORDER, id(power));
    }
    assertEquals(
        parse(PowerBar.CODEC, "['test:e','test:a','test:b','test:c','test:d']"),
        bar,
        "from the second slot on, then the first");
    assertEquals(
        PowerBar.EMPTY.with(0, id("a")), PowerBar.EMPTY.filled(PowerBar.IN_ORDER, id("a")));
    assertEquals(bar, bar.filled(PowerBar.DEFAULT_ORDER, id("a")), "a power is on one slot");
  }

  @Test
  @DisplayName("Placing a power that is on another slot swaps the two")
  void places() {
    final PowerBar bar = PowerBar.EMPTY.with(0, id("a")).with(1, id("b"));
    assertEquals(PowerBar.EMPTY.with(0, id("b")).with(1, id("a")), bar.placed(1, id("a")));
    assertEquals(PowerBar.EMPTY.with(1, id("b")).with(4, id("a")), bar.placed(4, id("a")));
    assertEquals(PowerBar.EMPTY.with(0, id("c")).with(1, id("b")), bar.placed(0, id("c")));
    assertEquals(bar, bar.placed(0, id("a")));
  }

  @Test
  @DisplayName("Only the powers kept stay, each on its slot")
  void keeps() {
    final PowerBar bar = PowerBar.EMPTY.with(0, id("a")).with(3, id("b"));
    assertEquals(PowerBar.EMPTY.with(3, id("b")), bar.keeping(id("b")::equals));
    assertTrue(bar.keeping(power -> false).isEmpty());
    assertEquals(OptionalInt.of(3), bar.slotOf(id("b")));
    assertEquals(OptionalInt.empty(), bar.slotOf(id("c")));
  }
}
