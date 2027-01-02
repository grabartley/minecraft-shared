package com.grahambartley.shared.datafiles.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.testsupport.FakeFiles;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DataFolderTest {

  private static final Identifier FIVE = Identifier.of("pack", "five");
  private static final Identifier SIX = Identifier.of("pack", "six");
  private static final Identifier SEVEN = Identifier.of("pack", "seven");

  private final DataFolder<Integer> sizes =
      new DataFolder<>(Identifier.of("test", "sizes"), "size", Codec.INT);

  private void reload(final Map<Identifier, String> files) {
    sizes.read(new FakeFiles(files));
  }

  private static Identifier file(final Identifier id) {
    return id.withPath(path -> "sizes/" + path + ".json");
  }

  @Test
  @DisplayName("nothing is there before the first load")
  void empty() {
    assertEquals(Map.of(), sizes.all());
    assertEquals(Optional.empty(), sizes.get(FIVE));
  }

  @Test
  @DisplayName("files of every namespace are found by id, and a broken one is not there")
  void loads() {
    reload(Map.of(file(FIVE), "5", file(SIX), "\"six\""));
    assertEquals(Map.of(FIVE, 5), sizes.all());
    assertEquals(Optional.of(5), sizes.get(FIVE));
    assertEquals(Optional.empty(), sizes.get(SIX));
  }

  @Test
  @DisplayName("a reload adds, changes and removes files, and a map taken earlier does not change")
  void reloads() {
    reload(Map.of(file(FIVE), "5", file(SIX), "6"));
    final Map<Identifier, Integer> earlier = sizes.all();
    reload(Map.of(file(SIX), "60", file(SEVEN), "7"));
    assertEquals(Map.of(SIX, 60, SEVEN, 7), sizes.all());
    assertEquals(Map.of(FIVE, 5, SIX, 6), earlier);
  }

  @Test
  @DisplayName("the values cannot be changed from outside")
  void unmodifiable() {
    reload(Map.of(file(FIVE), "5"));
    assertThrows(UnsupportedOperationException.class, () -> sizes.all().clear());
  }
}
