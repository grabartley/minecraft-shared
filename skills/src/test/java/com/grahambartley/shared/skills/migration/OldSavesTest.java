package com.grahambartley.shared.skills.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PoolProgress;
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
}
