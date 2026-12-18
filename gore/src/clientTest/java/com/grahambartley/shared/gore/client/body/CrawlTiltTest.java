package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.entity.EntityPose;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CrawlTiltTest {

  @ParameterizedTest(name = "player={0} legless={1} pose={2} swimming={3} -> {4}")
  @CsvSource({
    "false, true, SWIMMING, false, true",
    "false, false, SWIMMING, false, false",
    "false, true, STANDING, false, false",
    "false, true, SWIMMING, true, false",
    "false, false, SWIMMING, true, false",
    "true, true, SWIMMING, false, false"
  })
  void tiltsOnlyALeglessMobLyingLowThatIsNotSwimmingOnItsOwn(
      final boolean player,
      final boolean legless,
      final EntityPose pose,
      final boolean swimming,
      final boolean tilts) {
    assertEquals(tilts, CrawlTilt.tilts(player, legless, pose, swimming));
  }

  @ParameterizedTest(name = "water={0} pitch={1} -> {2}")
  @CsvSource({"false, 30.0, -90.0", "true, 30.0, -120.0", "true, -20.0, -70.0"})
  void liesFlatLikeACrawlingPlayer(final boolean inWater, final float pitch, final float degrees) {
    assertEquals(degrees, CrawlTilt.degrees(inWater, pitch), 1.0e-5F);
  }

  @ParameterizedTest(name = "size {0}: ({1}, {2})")
  @CsvSource({"1.0, -1.0, 0.3", "0.5, -0.5, 0.15"})
  void aSmallerBodyLiesNearerItsFeet(final float size, final float lowY, final float lowZ) {
    assertEquals(lowY, CrawlTilt.lowY(size), 1.0e-5F);
    assertEquals(lowZ, CrawlTilt.lowZ(size), 1.0e-5F);
  }
}
