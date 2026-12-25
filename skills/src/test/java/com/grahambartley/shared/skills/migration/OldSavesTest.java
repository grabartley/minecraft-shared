package com.grahambartley.shared.skills.migration;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillPool;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OldSavesTest {

  private static DataResult<Map<SkillPool, PoolProgress>> read(
      final NbtElement old, final Function<Integer, Map<SkillPool, PoolProgress>> convert) {
    return OldSaves.read(Codec.INT, convert, NbtOps.INSTANCE, old);
  }

  @Test
  @DisplayName("Old data is read with the mod's codec and turned into progress")
  void read() {
    assertEquals(
        Map.of(TestData.POOL, PoolProgress.EMPTY.withEarned(6)),
        read(NbtInt.of(6), points -> Map.of(TestData.POOL, PoolProgress.EMPTY.withEarned(points)))
            .getOrThrow());
  }

  @Test
  @DisplayName("Data the codec cannot read is an error")
  void unreadable() {
    assertTrue(read(NbtString.of("six"), points -> Map.of()).isError());
  }

  @Test
  @DisplayName("A mod's function that throws is an error, not a crash")
  void throwing() {
    assertTrue(
        read(
                NbtInt.of(6),
                points -> {
                  throw new IllegalStateException("broken");
                })
            .isError());
  }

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
        OldSaves.merge(current, old));
  }

  @Test
  @DisplayName("A skill known in both keeps its higher rank, whichever side has it")
  void higherRank() {
    final PoolProgress one = learned(PoolProgress.EMPTY, "a");
    final PoolProgress two = learned(PoolProgress.EMPTY, "a", "a");
    assertEquals(two, OldSaves.merge(one, two));
    assertEquals(two, OldSaves.merge(two, one));
  }

  @Test
  @DisplayName("The bar the player has now wins over the old one")
  void bar() {
    final PowerBar now = PowerBar.EMPTY.with(3, id("c"));
    assertEquals(
        now,
        OldSaves.merge(
                PoolProgress.EMPTY.withBar(now),
                PoolProgress.EMPTY.withBar(PowerBar.EMPTY.with(0, id("a"))))
            .bar()
            .orElseThrow());
  }
}
