package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.Translations;
import java.io.IOException;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class GoreLevelTest {

  @ParameterizedTest(name = "{0} is {1}")
  @CsvSource({"FULL, full", "REDUCED, reduced", "OFF, off"})
  @DisplayName("each level has a lower-case id that finds it again")
  void idsRoundTrip(final GoreLevel level, final String id) {
    assertEquals(id, level.id());
    assertEquals(Optional.of(level), GoreLevel.byId(id));
  }

  @ParameterizedTest(name = "\"{0}\"")
  @ValueSource(strings = {"", "FULL", "none", "reduce", " off"})
  @DisplayName("an unknown id finds no level")
  void unknownIds(final String id) {
    assertEquals(Optional.empty(), GoreLevel.byId(id));
  }

  static Stream<String> keys() {
    return Stream.concat(
        Stream.of(GoreLevel.OPTION_KEY, GoreLevel.TOOLTIP_KEY),
        Stream.of(GoreLevel.values()).map(GoreLevel::translationKey));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("keys")
  @DisplayName("the option, its tooltip and each level have their text in every language")
  void hasText(final String key) throws IOException {
    Translations.assertEverywhere(key);
  }
}
