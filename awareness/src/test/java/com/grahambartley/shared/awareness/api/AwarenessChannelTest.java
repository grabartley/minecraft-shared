package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.FallRule;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class AwarenessChannelTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void keepsWhatItWasBuiltWith() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "built"), FALL)
            .indicators(server -> false)
            .register();
    assertEquals(Identifier.of("channel_test", "built"), channel.id());
    assertFalse(channel.indicatorsOn(null));
  }

  @Test
  void byDefaultIndicatorsAreOn() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "defaults"), FALL).register();
    assertTrue(channel.indicatorsOn(null));
  }

  @Test
  void refusesMissingParts() {
    assertThrows(NullPointerException.class, () -> AwarenessChannel.builder(null, FALL));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "x"), null));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "y"), FALL).indicators(null));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "z"), FALL).seeThrough(null));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "w"), FALL).blocksSight(null));
  }
}
