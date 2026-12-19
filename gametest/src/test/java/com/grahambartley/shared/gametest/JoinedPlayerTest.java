package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JoinedPlayerTest {

  private final EmbeddedChannel channel = new EmbeddedChannel();
  private final JoinedPlayer joined = new JoinedPlayer(channel, List.of(), true);

  @Test
  @DisplayName("it keeps the channel and whether the player ticks")
  void keepsWhatItWasGiven() {
    assertSame(channel, joined.channel());
    assertTrue(joined.runsPlayerTick());
    assertFalse(new JoinedPlayer(channel, List.of(), false).runsPlayerTick());
  }

  @Test
  @DisplayName("a teleport is confirmed once, and a new teleport can be confirmed after it")
  void teleportsConfirmedOnce() {
    assertTrue(joined.confirmsTeleport(1));
    assertFalse(joined.confirmsTeleport(1));
    assertTrue(joined.confirmsTeleport(2));
    assertFalse(joined.confirmsTeleport(2));
  }

  @Test
  @DisplayName("actions run in the order they were added, each time")
  void actionsRunInOrder() {
    List<String> ran = new ArrayList<>();
    joined.beforeEachTick(() -> ran.add("first"));
    joined.beforeEachTick(() -> ran.add("second"));

    joined.runBeforeTick();
    joined.runBeforeTick();

    assertEquals(List.of("first", "second", "first", "second"), ran);
  }

  @Test
  @DisplayName("an action added while actions run waits for the next tick")
  void actionAddedWhileRunning() {
    List<String> ran = new ArrayList<>();
    joined.beforeEachTick(
        () -> {
          ran.add("outer");
          if (ran.size() == 1) {
            joined.beforeEachTick(() -> ran.add("inner"));
          }
        });

    joined.runBeforeTick();
    assertEquals(List.of("outer"), ran);

    joined.runBeforeTick();
    assertEquals(List.of("outer", "outer", "inner"), ran);
  }
}
