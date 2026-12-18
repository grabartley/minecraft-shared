package com.grahambartley.shared.config.access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestLanguage;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigAccessTest {

  private static final GameProfile OWNER = new GameProfile(UUID.randomUUID(), "Alex");
  private static final GameProfile GUEST = new GameProfile(UUID.randomUUID(), "Steve");

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  static Stream<Arguments> players() {
    return Stream.of(
        Arguments.of("operator on a dedicated server", true, Optional.empty(), GUEST, true),
        Arguments.of("non-operator on a dedicated server", false, Optional.empty(), GUEST, false),
        Arguments.of("singleplayer owner with cheats off", false, Optional.of(OWNER), OWNER, true),
        Arguments.of(
            "owner whose name differs only in case",
            false,
            Optional.of(OWNER),
            new GameProfile(UUID.randomUUID(), "alex"),
            true),
        Arguments.of("LAN guest who is not an operator", false, Optional.of(OWNER), GUEST, false),
        Arguments.of("LAN guest who is an operator", true, Optional.of(OWNER), GUEST, true));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("players")
  @DisplayName("operators and the singleplayer owner can edit, nobody else")
  void canEdit(
      final String who,
      final boolean operator,
      final Optional<GameProfile> host,
      final GameProfile player,
      final boolean expected) {
    assertEquals(expected, ConfigAccess.canEdit(operator, host, player));
  }

  @Test
  @DisplayName("the read only reason says who can edit and the level is vanilla's operator level")
  void reason() {
    assertEquals(2, ConfigAccess.OPERATOR_LEVEL);
    assertEquals(
        "Only operators can change world settings", ConfigAccess.readOnlyReason().getString());
  }
}
