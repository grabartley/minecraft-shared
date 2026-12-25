package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.LimbCondition;
import com.grahambartley.shared.gore.api.LostPart;
import com.grahambartley.shared.gore.api.Regrow;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.WoundLook;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class WoundLooksTest {

  static final BodyState OLD_AND_NEW =
      BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 0L, 100).cut(BodyPart.HEAD, 1000L, 100);

  @ParameterizedTest(name = "gore {0}")
  @CsvSource({"FULL", "REDUCED", "OFF"})
  @DisplayName("each lost part is grouped under its own look, so an old and a new cut differ")
  void groups(final GoreLevel gore) {
    final Map<WoundLook, Set<BodyPart>> looks =
        WoundLooks.byLook(OLD_AND_NEW, 1050L, gore, (part, look) -> look);
    final WoundLook fresh =
        gore == GoreLevel.OFF
            ? WoundLooks.WRAPPED
            : gore == GoreLevel.REDUCED ? WoundLooks.DRIED : WoundLooks.FRESH;
    final WoundLook old = gore == GoreLevel.OFF ? WoundLooks.WRAPPED : WoundLooks.CLOSED;
    final Map<WoundLook, Set<BodyPart>> expected =
        fresh == old
            ? Map.of(fresh, Set.of(BodyPart.LEFT_ARM, BodyPart.HEAD))
            : Map.of(fresh, Set.of(BodyPart.HEAD), old, Set.of(BodyPart.LEFT_ARM));
    assertEquals(expected, looks);
  }

  @ParameterizedTest(name = "gore {0}")
  @CsvSource({"FULL", "OFF"})
  @DisplayName("a whole body has no wounds to draw")
  void whole(final GoreLevel gore) {
    assertEquals(Map.of(), WoundLooks.byLook(BodyState.WHOLE, 0L, gore, (part, look) -> look));
  }

  @Test
  @DisplayName("a mod's own look for a part replaces the default and groups apart from the rest")
  void chosen() {
    final WoundLook grown = new WoundLook(Identifier.of("test", "textures/entity/wound/grown.png"));
    assertEquals(
        Map.of(grown, Set.of(BodyPart.LEFT_ARM), WoundLooks.FRESH, Set.of(BodyPart.HEAD)),
        WoundLooks.byLook(
            OLD_AND_NEW,
            1050L,
            GoreLevel.FULL,
            (part, look) -> part == BodyPart.LEFT_ARM ? grown : look));
  }

  static Stream<WoundLook> looks() {
    return Stream.of(WoundLooks.FRESH, WoundLooks.DRIED, WoundLooks.CLOSED, WoundLooks.WRAPPED);
  }

  private static WoundLook named(final String name) {
    return switch (name) {
      case "FRESH" -> WoundLooks.FRESH;
      case "DRIED" -> WoundLooks.DRIED;
      case "CLOSED" -> WoundLooks.CLOSED;
      default -> WoundLooks.WRAPPED;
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
  void look(final GoreLevel gore, final WoundLooks.Stage stage, final String expected) {
    assertEquals(named(expected), WoundLooks.of(gore, stage));
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource({"FULL, FRESH", "REDUCED, DRIED", "OFF, ''"})
  @DisplayName("a severed piece shows a fresh cut, a dried one on Reduced, and none on Off")
  void piece(final GoreLevel gore, final String expected) {
    assertEquals(
        expected.isEmpty() ? Optional.empty() : Optional.of(named(expected)),
        WoundLooks.ofPiece(gore));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("looks")
  @DisplayName("every look the module draws ships its texture in the module's namespace")
  void ships(final WoundLook look) {
    assertEquals("gb_gore", look.texture().getNamespace());
    assertTrue(
        Files.exists(
            Path.of("src/main/resources/assets/gb_gore").resolve(look.texture().getPath())));
  }

  @ParameterizedTest(name = "cut at 100 bleeding {0} ticks, regrow left {1}, at {2}: {3}")
  @CsvSource({
    "1200, -1, 150, FRESH",
    "1200, -1, 1299, FRESH",
    "1200, -1, 1300, CLOSED",
    "0, -1, 100, CLOSED",
    "400, 9500, 150, FRESH",
    "400, 9500, 9000, CLOSED"
  })
  @DisplayName("an open wound is fresh, and it closes over once it stops bleeding")
  void stage(
      final int bleedTicks, final int left, final long now, final WoundLooks.Stage expected) {
    final LostPart lost =
        new LostPart(
            LimbCondition.MISSING,
            100L,
            bleedTicks,
            left < 0 ? Optional.empty() : Optional.of(new Regrow(left, 24_000)));
    assertEquals(expected, WoundLooks.Stage.of(lost, now));
  }
}
