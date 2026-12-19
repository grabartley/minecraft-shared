package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JoinedPlayerTest {

  private static final GameProfile PROFILE = new GameProfile(new UUID(0L, 1L), "gb-test-1");

  private final EmbeddedChannel channel = new EmbeddedChannel();
  private final List<String> ran = new ArrayList<>();

  private JoinedPlayer joined(boolean runsPlayerTick) {
    return new JoinedPlayer(PROFILE, null, channel, List.of(), runsPlayerTick);
  }

  @Test
  @DisplayName("it keeps the profile and the channel")
  void keepsWhatItWasGiven() {
    JoinedPlayer joined = joined(true);
    assertSame(PROFILE, joined.profile());
    assertSame(channel, joined.channel());
  }

  @Test
  @DisplayName("a teleport is confirmed once, and a new teleport can be confirmed after it")
  void teleportsConfirmedOnce() {
    JoinedPlayer joined = joined(true);
    assertTrue(joined.confirmsTeleport(1));
    assertFalse(joined.confirmsTeleport(1));
    assertTrue(joined.confirmsTeleport(2));
    assertFalse(joined.confirmsTeleport(2));
  }

  @Test
  @DisplayName("each tick runs the actions in the order they were added, then the player tick")
  void actionsThenPlayerTick() {
    JoinedPlayer joined = joined(true);
    joined.beforeEachTick(() -> ran.add("first"));
    joined.beforeEachTick(() -> ran.add("second"));

    joined.tick(() -> ran.add("player"));
    joined.tick(() -> ran.add("player"));

    assertEquals(List.of("first", "second", "player", "first", "second", "player"), ran);
  }

  @Test
  @DisplayName("without the player tick, the actions still run")
  void withoutPlayerTick() {
    JoinedPlayer joined = joined(false);
    joined.beforeEachTick(() -> ran.add("action"));

    joined.tick(() -> ran.add("player"));

    assertEquals(List.of("action"), ran);
  }

  @Test
  @DisplayName("an action added while actions run waits for the next tick")
  void actionAddedWhileRunning() {
    JoinedPlayer joined = joined(false);
    joined.beforeEachTick(
        () -> {
          ran.add("outer");
          if (ran.size() == 1) {
            joined.beforeEachTick(() -> ran.add("inner"));
          }
        });

    joined.tick(() -> {});
    assertEquals(List.of("outer"), ran);

    joined.tick(() -> {});
    assertEquals(List.of("outer", "outer", "inner"), ran);
  }
}
