package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
            ? WoundLook.WRAPPED
            : gore == GoreLevel.REDUCED ? WoundLook.DRIED : WoundLook.FRESH;
    final WoundLook old = gore == GoreLevel.OFF ? WoundLook.WRAPPED : WoundLook.CLOSED;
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
        Map.of(grown, Set.of(BodyPart.LEFT_ARM), WoundLook.FRESH, Set.of(BodyPart.HEAD)),
        WoundLooks.byLook(
            OLD_AND_NEW,
            1050L,
            GoreLevel.FULL,
            (part, look) -> part == BodyPart.LEFT_ARM ? grown : look));
  }
}
