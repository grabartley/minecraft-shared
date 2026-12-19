package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JoinedPlayersTest {

  private static final GameProfile FIRST = new GameProfile(new UUID(0L, 1L), "gb-test-1");
  private static final GameProfile SECOND = new GameProfile(new UUID(0L, 2L), "gb-test-2");

  private final JoinedPlayer first = joined(FIRST);
  private final JoinedPlayer second = joined(SECOND);

  private static JoinedPlayer joined(GameProfile profile) {
    return new JoinedPlayer(profile, null, new EmbeddedChannel(), List.of(), true);
  }

  @AfterEach
  void forgetEveryone() {
    JoinedPlayers.forget(FIRST.getId());
    JoinedPlayers.forget(SECOND.getId());
  }

  @Test
  @DisplayName("a joined player is found by its id")
  void findsById() {
    JoinedPlayers.add(first);

    assertEquals(Optional.of(first), JoinedPlayers.find(FIRST.getId()));
    assertSame(first, JoinedPlayers.of(FIRST));
    assertEquals(Optional.empty(), JoinedPlayers.find(SECOND.getId()));
  }

  @Test
  @DisplayName("a player that did not join through TestPlayers is refused by name")
  void refusesOthers() {
    IllegalArgumentException refused =
        assertThrows(IllegalArgumentException.class, () -> JoinedPlayers.of(SECOND));
    assertEquals("gb-test-2 did not join through TestPlayers", refused.getMessage());
  }

  @Test
  @DisplayName("a forgotten player is no longer found")
  void forgets() {
    JoinedPlayers.add(first);
    JoinedPlayers.forget(FIRST.getId());

    assertEquals(Optional.empty(), JoinedPlayers.find(FIRST.getId()));
  }

  @Test
  @DisplayName("players on a server are listed in the order they joined")
  void listsInJoinOrder() {
    JoinedPlayers.add(second);
    JoinedPlayers.add(first);

    assertEquals(List.of(second, first), JoinedPlayers.on(null));
  }
}
