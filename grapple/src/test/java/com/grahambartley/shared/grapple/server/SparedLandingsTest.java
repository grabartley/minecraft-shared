package com.grahambartley.shared.grapple.server;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SparedLandingsTest {

  private static final UUID PLAYER = new UUID(0L, 1L);
  private static final UUID OTHER = new UUID(0L, 2L);

  private final SparedLandings landings = new SparedLandings();

  private void tick(final int ticks, final boolean here, final boolean landed) {
    for (int tick = 0; tick < ticks; tick++) {
      landings.tick(player -> here, player -> landed);
    }
  }

  @Test
  @DisplayName("one landing is spared, and only for that player")
  void sparesOne() {
    landings.spare(PLAYER, 1);
    assertFalse(landings.spend(OTHER));
    assertTrue(landings.spend(PLAYER));
    assertFalse(landings.spend(PLAYER));
  }

  @Test
  @DisplayName("a player still on the ground keeps it until a last push could have lifted them")
  void keptUntilTakeOff() {
    landings.spare(PLAYER, 5);
    tick(5, true, true);
    assertTrue(landings.spend(PLAYER));
  }

  @Test
  @DisplayName("a player on the ground after that has landed")
  void usedUpByLanding() {
    landings.spare(PLAYER, 5);
    tick(6, true, true);
    assertFalse(landings.spend(PLAYER));
  }

  @Test
  @DisplayName("a player in the air keeps it however long they fall")
  void keptInTheAir() {
    landings.spare(PLAYER, 1);
    tick(200, true, false);
    assertTrue(landings.spend(PLAYER));
  }

  @Test
  @DisplayName("ticks of a world the player is not in do not count")
  void otherWorlds() {
    landings.spare(PLAYER, 1);
    tick(20, false, true);
    assertTrue(landings.spend(PLAYER));
  }
}
