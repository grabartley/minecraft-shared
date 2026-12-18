package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.bleed.WoundStage;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class WoundLookTest {

  static Stream<WoundLook> looks() {
    return Stream.of(WoundLook.FRESH, WoundLook.DRIED, WoundLook.CLOSED, WoundLook.WRAPPED);
  }

  private static WoundLook named(final String name) {
    return switch (name) {
      case "FRESH" -> WoundLook.FRESH;
      case "DRIED" -> WoundLook.DRIED;
      case "CLOSED" -> WoundLook.CLOSED;
      default -> WoundLook.WRAPPED;
    };
  }

  @ParameterizedTest(name = "{0}, {1}: {2}")
  @CsvSource({
    "FULL, FRESH, FRESH",
    "FULL, CLOSED, CLOSED",
    "REDUCED, FRESH, DRIED",
    "REDUCED, CLOSED, CLOSED",
    "OFF, FRESH, WRAPPED",
    "OFF, CLOSED, WRAPPED"
  })
  @DisplayName("gore picks wet or dried blood, and Off always shows a wrapped stump")
  void look(final GoreLevel gore, final WoundStage stage, final String expected) {
    assertEquals(named(expected), WoundLook.of(gore, stage));
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource({"FULL, FRESH", "REDUCED, DRIED", "OFF, ''"})
  @DisplayName("a severed piece shows a fresh cut, a dried one on Reduced, and none on Off")
  void piece(final GoreLevel gore, final String expected) {
    assertEquals(
        expected.isEmpty() ? Optional.empty() : Optional.of(named(expected)),
        WoundLook.ofPiece(gore));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("looks")
  @DisplayName("every look the module draws ships its texture in the module's namespace")
  void ships(final WoundLook look) {
    assertEquals("grahambartley_gore", look.texture().getNamespace());
    assertTrue(
        Files.exists(
            Path.of("src/main/resources/assets/grahambartley_gore")
                .resolve(look.texture().getPath())));
  }
}
