package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EaseTest {

  @ParameterizedTest
  @CsvSource({"-1.0, 0.0", "0.0, 0.0", "0.5, 0.875", "1.0, 1.0", "3.0, 1.0"})
  void easesOutAndStaysInRange(final float progress, final float eased) {
    assertEquals(eased, Ease.out(progress), 1.0e-6F);
  }

  @Test
  void movesFastestAtTheStart() {
    final float first = Ease.out(0.25F) - Ease.out(0.0F);
    final float last = Ease.out(1.0F) - Ease.out(0.75F);
    assertTrue(first > last);
  }
}
