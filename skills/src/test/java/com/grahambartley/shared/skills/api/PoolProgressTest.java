package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PoolProgressTest {

  private static final DataKey<String> PATH = DataKey.of(id("path"), Codec.STRING);

  @Test
  @DisplayName("Free points are earned and given points less what was paid")
  void points() {
    final PoolProgress progress =
        PoolProgress.EMPTY
            .withEarned(5)
            .withGiven(2)
            .withLearned(List.of(new LearnedSkill(id("a"), 1), new LearnedSkill(id("a"), 3)));
    assertEquals(4, progress.spent());
    assertEquals(3, progress.free());
    assertEquals(2, progress.rank(id("a")));
    assertTrue(progress.owns(id("a")));
    assertFalse(progress.owns(id("b")));
    assertEquals(0, progress.withEarned(0).free());
  }

  @Test
  @DisplayName("Everything is saved and read back the same")
  void saved() {
    final PoolProgress progress =
        learned(PoolProgress.EMPTY, "a", "missing", "a")
            .withEarned(7)
            .withGiven(4)
            .withExperience(12.625)
            .withBar(PowerBar.EMPTY.with(2, id("a")))
            .withNote(PATH, "north")
            .withRevision(3);
    final PoolProgress read =
        PoolProgress.CODEC
            .parse(
                NbtOps.INSTANCE,
                PoolProgress.CODEC.encodeStart(NbtOps.INSTANCE, progress).getOrThrow())
            .getOrThrow();
    assertEquals(progress, read);
    assertEquals("north", read.notes().get(PATH).orElseThrow());
  }

  @Test
  @DisplayName("A broken part of a save is dropped without losing the rest")
  void brokenParts() {
    final PoolProgress read =
        parse(
            PoolProgress.CODEC,
            "{earned:7,given:-3,experience:'lots',learned:[{skill:'Not An Id'},{skill:'test:a',paid:2}],bar:4}");
    assertEquals(
        PoolProgress.EMPTY.withEarned(7).withLearned(List.of(new LearnedSkill(id("a"), 2))), read);
  }

  @Test
  @DisplayName("Numbers stay in range")
  void ranges() {
    assertEquals(PoolProgress.MAX_POINTS, PoolProgress.EMPTY.withEarned(200_000).earned());
    assertEquals(0, PoolProgress.EMPTY.withGiven(-1).given());
    assertEquals(0.0, PoolProgress.EMPTY.withExperience(Double.NaN).experience());
    assertEquals(0.0, PoolProgress.EMPTY.withExperience(-1.0).experience());
  }
}
