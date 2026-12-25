package com.grahambartley.shared.config.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnglishLinesTest {

  @TempDir private Path folder;

  private final EnglishLines lines = new EnglishLines();

  @BeforeEach
  void installMods() throws IOException {
    write("rewording", "library", "{\"library.done\": \"Finished\"}");
    write("library", "library", "{\"library.done\": \"Done\", \"library.reset\": \"Reset\"}");
    write("broken", "broken", "{\"broken.name\": ");
    write("mod", "mod", "{\"mod.radius\": \"Radius of %s\"}");
    Files.createDirectories(folder.resolve("no_assets"));
    for (final String mod : List.of("rewording", "library", "broken", "no_assets", "mod")) {
      lines.add(mod, List.of(folder.resolve(mod)));
    }
  }

  @ParameterizedTest(name = "{0} reads {1}")
  @CsvSource({"mod.radius, Radius of %s", "library.reset, Reset", "library.done, Finished"})
  @DisplayName("a line comes from the mod that owns it, unless another mod rewords it")
  void aLineComesFromItsMod(final String key, final String expected) {
    assertEquals(Optional.of(expected), lines.line(key));
  }

  @Test
  @DisplayName("a key that no readable lang file has gives nothing")
  void aMissingKeyGivesNothing() {
    assertEquals(Optional.empty(), lines.line("broken.name"));
  }

  private void write(final String mod, final String namespace, final String json)
      throws IOException {
    final Path file = folder.resolve(mod).resolve("assets/" + namespace + "/lang/en_us.json");
    Files.createDirectories(file.getParent());
    Files.writeString(file, json);
  }
}
