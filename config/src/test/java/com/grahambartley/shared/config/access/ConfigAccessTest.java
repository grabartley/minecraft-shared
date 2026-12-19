package com.grahambartley.shared.config.access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestLanguage;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigAccessTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  static Stream<Arguments> players() {
    return Stream.of(
        Arguments.of("operator on a dedicated server", true, false, true),
        Arguments.of("non-operator on a dedicated server", false, false, false),
        Arguments.of("singleplayer or LAN host with cheats off", false, true, true),
        Arguments.of("operator who is also the host", true, true, true));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("players")
  @DisplayName("operators and the host can edit, nobody else")
  void canEdit(
      final String who, final boolean operator, final boolean host, final boolean expected) {
    assertEquals(expected, ConfigAccess.canEdit(operator, host));
  }

  @Test
  @DisplayName("the read only reason says who can edit and the level is vanilla's operator level")
  void reason() {
    assertEquals(2, ConfigAccess.OPERATOR_LEVEL);
    assertEquals(
        "Only operators can change world settings", ConfigAccess.readOnlyReason().getString());
  }
}
