package com.grahambartley.shared.skills.migration;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.mojang.serialization.Codec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OldProgressTest {

  private static final DataKey<String> PATH = DataKey.of(id("path"), Codec.STRING);
  private static final DataKey<String> HOME = DataKey.of(id("home"), Codec.STRING);

  @Test
  @DisplayName("Points and experience add up, and a skill known in both is paid for once")
  void merge() {
    final PoolProgress old =
        learned(PoolProgress.EMPTY, "a", "a", "b")
            .withEarned(8)
            .withGiven(1)
            .withExperience(3.0)
            .withNote(PATH, "old")
            .withNote(HOME, "old")
            .withBar(PowerBar.EMPTY.with(0, id("a")))
            .withRevision(1);
    final PoolProgress current =
        learned(PoolProgress.EMPTY, "a", "c")
            .withEarned(4)
            .withGiven(2)
            .withExperience(5.0)
            .withNote(PATH, "new")
            .withRevision(2);
    assertEquals(
        learned(PoolProgress.EMPTY, "a", "a", "b", "c")
            .withEarned(12)
            .withGiven(3)
            .withExperience(8.0)
            .withNote(PATH, "new")
            .withNote(HOME, "old")
            .withBar(PowerBar.EMPTY.with(0, id("a")))
            .withRevision(1),
        OldProgress.merge(current, old));
  }

  @Test
  @DisplayName("A skill known in both keeps its higher rank, whichever side has it")
  void higherRank() {
    final PoolProgress one = learned(PoolProgress.EMPTY, "a");
    final PoolProgress two = learned(PoolProgress.EMPTY, "a", "a");
    assertEquals(two, OldProgress.merge(one, two));
    assertEquals(two, OldProgress.merge(two, one));
  }

  @Test
  @DisplayName("The bar the player has now wins over the old one")
  void bar() {
    final PowerBar now = PowerBar.EMPTY.with(3, id("c"));
    assertEquals(
        now,
        OldProgress.merge(
                PoolProgress.EMPTY.withBar(now),
                PoolProgress.EMPTY.withBar(PowerBar.EMPTY.with(0, id("a"))))
            .bar()
            .orElseThrow());
  }
}
