package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FadeTest {

  @Test
  void aWatcherNotRemovedIsFullyShown() {
    assertEquals(1.0F, Fade.alpha(-1, 500.0F));
    assertFalse(Fade.gone(-1, 500));
  }

  @ParameterizedTest
  @CsvSource({"100.0, 1.0", "105.0, 0.75", "110.0, 0.5", "120.0, 0.0", "200.0, 0.0"})
  void fadesOutOverTwentyTicks(final float now, final float alpha) {
    assertEquals(alpha, Fade.alpha(100, now), 1.0e-5F);
  }

  @Test
  void isGoneOnceTheFadeEnds() {
    assertFalse(Fade.gone(100, 119));
    assertTrue(Fade.gone(100, 120));
  }
}
