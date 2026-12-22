package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NoticeRateTest {

  private static final double CLOSE = 1.0e-9;

  @ParameterizedTest
  @CsvSource({
    "0, 16, 0.5",
    "4, 16, 0.5",
    "10, 16, 1.75",
    "16, 16, 3.0",
    "20, 16, 3.0",
    "2, 8, 0.5",
    "5, 8, 1.75",
    "8, 8, 3.0"
  })
  void reactionRisesEvenlyFromAQuarterOfTheRangeToTheWholeOfIt(
      final double distance, final double range, final double seconds) {
    assertEquals(seconds, NoticeRate.reactionSeconds(distance, range), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({
    "4, 0, 15, 200",
    "16, 0, 15, 33.333333333333336",
    "4, 30, 15, 200",
    "4, 31, 15, 100",
    "4, -31, 15, 100",
    "4, 0, 5, 200",
    "4, 0, 4, 100",
    "4, 45, 0, 50"
  })
  void theRateIsHalvedOffCentreAndHalvedAgainInTheDark(
      final double distance, final double off, final int light, final double rate) {
    assertEquals(rate, NoticeRate.perSecond(distance, 16.0, off, light), CLOSE);
  }

  @Test
  void aSightingGivesItsDistanceAndHowFarOffCentreItWas() {
    final Sighting sighting = new Sighting(Vec3d.ZERO, 16.0, -40.0);
    assertEquals(100.0 / 3.0 / 2.0, NoticeRate.perSecond(sighting, 16.0, 15), CLOSE);
  }

  @Test
  void overSpreadsARateAcrossTicks() {
    assertEquals(20.0, NoticeRate.over(200.0, 2), CLOSE);
    assertEquals(0.0, NoticeRate.over(200.0, 0), CLOSE);
  }
}
