package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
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
}
