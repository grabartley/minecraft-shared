package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.entity.EntityPose;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CrawlTiltTest {

  @ParameterizedTest(name = "player={0} legless={1} pose={2} -> {3}")
  @CsvSource({
    "false, true, SWIMMING, true",
    "false, false, SWIMMING, false",
    "false, true, STANDING, false",
    "true, true, SWIMMING, false"
  })
  void tiltsOnlyALeglessMobLyingLow(
      final boolean player, final boolean legless, final EntityPose pose, final boolean tilts) {
    assertEquals(tilts, CrawlTilt.tilts(player, legless, pose));
  }

  @ParameterizedTest(name = "size {0}: ({1}, {2})")
  @CsvSource({"1.0, -1.0, 0.3", "0.5, -0.5, 0.15"})
  void aSmallerBodyLiesNearerItsFeet(final float size, final float lowY, final float lowZ) {
    assertEquals(lowY, CrawlTilt.lowY(size), 1.0e-5F);
    assertEquals(lowZ, CrawlTilt.lowZ(size), 1.0e-5F);
  }
}
