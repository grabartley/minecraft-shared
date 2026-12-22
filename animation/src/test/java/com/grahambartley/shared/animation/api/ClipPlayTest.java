package com.grahambartley.shared.animation.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClipPlayTest {

  private static final ClipPlay PLAY =
      ClipPlay.once(new Clip(Identifier.of("test", "player"), "wave"), ClipChannel.ACTION);

  @Test
  @DisplayName("a clip plays once at its own length unless told otherwise")
  void defaults() {
    assertFalse(PLAY.held());
    assertEquals(0, PLAY.ticks());
    assertFalse(PLAY.waitsForBlend());
    assertFalse(PLAY.followsLook());
    assertEquals(ClipHand.AS_AUTHORED, PLAY.hand());
    assertTrue(ClipPlay.held(PLAY.clip(), PLAY.channel()).held());
  }

  @Test
  @DisplayName("each option changes only itself")
  void options() {
    assertEquals(
        new ClipPlay(PLAY.clip(), PLAY.channel(), false, 2, 4, 30, true, true, ClipHand.ONLY_OFF),
        PLAY.blending(2, 4).lasting(30).afterBlend().followingLook().with(ClipHand.ONLY_OFF));
  }

  @ParameterizedTest
  @CsvSource({"1, 3", "5, 3", "3, 1", "3, 5", "0, 0"})
  @DisplayName("a clip never blends faster than 2 ticks or slower than 4")
  void blendLimits(final int in, final int out) {
    assertThrows(IllegalArgumentException.class, () -> PLAY.blending(in, out));
  }

  @Test
  @DisplayName("a clip cannot last less than no time")
  void negativeLength() {
    assertThrows(IllegalArgumentException.class, () -> PLAY.lasting(-1));
  }
}
