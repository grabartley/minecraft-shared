package com.grahambartley.shared.gore.client.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BloodSplatParticleTest {

  @ParameterizedTest(name = "age {0}: shade {1}")
  @CsvSource({"-5, 1.0", "0, 1.0", "600, 1.0", "1200, 0.775", "1800, 0.55", "6000, 0.55"})
  @DisplayName("blood is bright for half a minute, then darkens and stays dark")
  void shade(final int age, final float expected) {
    assertEquals(expected, BloodSplatParticle.shade(age), 1.0e-4F);
  }

  @ParameterizedTest(name = "gore share {0}, pool {1}, roll {2}: {3} ticks")
  @CsvSource({
    "1.0, false, 0.0, 5400",
    "1.0, false, 1.0, 7200",
    "1.0, false, 0.5, 6300",
    "1.0, true, 0.0, 6210",
    "1.0, true, 1.0, 8280",
    "0.5, false, 0.0, 2700",
    "0.5, true, 1.0, 4140",
    "0.0, false, 0.5, 0",
    "1.0, false, -1.0, 5400",
    "1.0, false, 2.0, 7200"
  })
  @DisplayName("blood lasts four and a half to six minutes, pools longer, reduced gore half")
  void bloodLife(final float share, final boolean pool, final float roll, final int expected) {
    assertEquals(expected, BloodSplatParticle.life(share, pool, roll));
  }
}
