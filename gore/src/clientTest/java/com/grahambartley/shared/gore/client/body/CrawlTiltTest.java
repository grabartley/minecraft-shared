package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CrawlTiltTest {

  @ParameterizedTest(name = "player={0} tracked={1} leaning={2} -> {3}")
  @CsvSource({
    "false, true, 0.5, true",
    "false, true, 0.0, false",
    "true, true, 1.0, false",
    "false, false, 1.0, false"
  })
  void tiltsOnlyLeaningMobsWithABody(
      final boolean player, final boolean tracked, final float leaning, final boolean tilts) {
    assertEquals(tilts, CrawlTilt.tilts(player, tracked, leaning));
  }

  @ParameterizedTest(name = "leaning={0} water={1} pitch={2} -> {3}")
  @CsvSource({
    "0.0, false, 30.0, 0.0",
    "1.0, false, 30.0, -90.0",
    "0.5, false, 30.0, -45.0",
    "1.0, true, 30.0, -120.0",
    "0.5, true, -20.0, -35.0"
  })
  void liesFlatLikeACrawlingPlayer(
      final float leaning, final boolean inWater, final float pitch, final float degrees) {
    assertEquals(degrees, CrawlTilt.degrees(leaning, inWater, pitch), 1.0e-5F);
  }
}
