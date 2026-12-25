package com.grahambartley.shared.gore.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FlatDecalParticleTest {

  private static final float SHADER_DISCARD = 0.1F;

  private static float faintestShipped;

  @BeforeAll
  static void readShippedSprites() throws IOException {
    faintestShipped = 1.0F;
    for (final String name :
        new String[] {
          "blood_splat_0",
          "blood_splat_1",
          "blood_splat_2",
          "blood_splat_3",
          "blood_splat_body_0",
          "blood_splat_body_1",
          "blood_splat_body_2",
          "blood_splat_body_3"
        }) {
      try (InputStream in =
          FlatDecalParticleTest.class.getResourceAsStream(
              "/assets/gb_gore/textures/particle/" + name + ".png")) {
        final BufferedImage image = ImageIO.read(in);
        for (int y = 0; y < image.getHeight(); y++) {
          for (int x = 0; x < image.getWidth(); x++) {
            final int alpha = image.getRGB(x, y) >>> 24;
            if (alpha > 0) {
              faintestShipped = Math.min(faintestShipped, alpha / 255.0F);
            }
          }
        }
      }
    }
  }

  @ParameterizedTest(name = "age {0}: wetness {1}")
  @CsvSource({"-10, 1.0", "0, 1.0", "600, 1.0", "900, 0.75", "1200, 0.5", "1800, 0.0", "9000, 0.0"})
  @DisplayName("a decal is wet for half a minute, then dries over a minute")
  void wetness(final int age, final float expected) {
    assertEquals(expected, FlatDecalParticle.wetness(age), 1.0e-4F);
  }

  @ParameterizedTest(name = "age {0} of {1}, fade {2}: alpha {3}")
  @CsvSource({
    "0, 1000, 100, 1.0",
    "900, 1000, 100, 1.0",
    "950, 1000, 100, 0.15573",
    "1000, 1000, 100, 0.096226"
  })
  @DisplayName("alpha stays full until the fade, then falls")
  void alpha(final int age, final int maxAge, final int fade, final float expected) {
    assertEquals(expected, FlatDecalParticle.fadedAlpha(age, maxAge, fade), 1.0e-4F);
  }

  @ParameterizedTest(name = "age {0}")
  @ValueSource(ints = {0, 500, 899, 900})
  @DisplayName("every shipped pixel shows until the fade starts")
  void keepsEveryPixelBeforeTheFade(final int age) {
    assertTrue(faintestShipped * FlatDecalParticle.fadedAlpha(age, 1000, 100) >= SHADER_DISCARD);
  }

  @ParameterizedTest(name = "step {0} of the fade")
  @ValueSource(ints = {10, 30, 50, 70})
  @DisplayName("the fade drops the faintest pixels first while solid ones stay")
  void dissolvesFromTheFaintestPixel(final int step) {
    final float alpha = FlatDecalParticle.fadedAlpha(900 + step, 1000, 100);
    assertTrue(alpha >= SHADER_DISCARD, "a solid pixel stays");
    assertFalse(faintestShipped * alpha >= SHADER_DISCARD, "the faintest pixel is gone");
  }

  @ParameterizedTest(name = "age {0} of 1000")
  @ValueSource(ints = {996, 1000})
  @DisplayName("solid pixels go before the last tick, so nothing pops")
  void nothingIsLeftAtTheEnd(final int age) {
    assertFalse(FlatDecalParticle.fadedAlpha(age, 1000, 100) >= SHADER_DISCARD);
  }

  @ParameterizedTest(name = "wetness {0}: rim {1}, body {2}")
  @CsvSource({
    "0.0, 0.008, 0.018",
    "0.5, 0.010, 0.023",
    "1.0, 0.012, 0.028",
    "-1.0, 0.008, 0.018",
    "2.0, 0.012, 0.028"
  })
  @DisplayName("wetter decals sit higher, so fresh blood lies on top of old")
  void lift(final float wetness, final double rim, final double body) {
    assertEquals(rim, FlatDecalParticle.rimLift(wetness), 1.0e-9);
    assertEquals(body, FlatDecalParticle.bodyLift(wetness), 1.0e-9);
  }

  @ParameterizedTest(name = "rim wetness {0} under body wetness {1}")
  @CsvSource({"1.0, 0.0", "1.0, 1.0", "0.0, 0.0", "0.5, 0.2"})
  @DisplayName("every rim lies under every body, so no outline shows inside a patch")
  void rimsStayUnderBodies(final float rimWetness, final float bodyWetness) {
    assertTrue(FlatDecalParticle.rimLift(rimWetness) < FlatDecalParticle.bodyLift(bodyWetness));
    assertTrue(FlatDecalParticle.ANCHOR <= FlatDecalParticle.rimLift(rimWetness));
  }

  @ParameterizedTest(name = "{0} shapes, roll {1}: rim {2}, body {3}, last {4}")
  @CsvSource({
    "4, 0, 0, 4, 7",
    "4, 3, 3, 7, 7",
    "4, 6, 2, 6, 7",
    "4, -1, 3, 7, 7",
    "3, 5, 2, 5, 5",
    "1, 9, 0, 1, 1"
  })
  @DisplayName("each rim sprite pairs with the body sprite of the same shape")
  void pairs(final int count, final int roll, final int rim, final int body, final int last) {
    final FlatDecalParticle.Shapes shapes = new FlatDecalParticle.Shapes(count);
    assertEquals(rim, shapes.rim(roll));
    assertEquals(body, shapes.body(roll));
    assertEquals(last, shapes.lastSprite());
  }

  @Test
  @DisplayName("a decal must have a shape")
  void needsAShape() {
    assertThrows(IllegalArgumentException.class, () -> new FlatDecalParticle.Shapes(0));
  }

  @ParameterizedTest(name = "life {0} at age {1} joined by life {2}: {3}")
  @CsvSource({"6000, 1000, 5500, 5500", "6000, 100, 5500, 5900", "6000, 0, 0, 6000"})
  @DisplayName("a joined patch lives as long as the longer of what it had left and the new splat")
  void joinedLife(final int maxAge, final int age, final int incoming, final int expected) {
    assertEquals(expected, FlatDecalParticle.joinedLife(maxAge, age, incoming));
  }

  @ParameterizedTest(name = "life {0} at age {1} with fade {2}: life {3}, fade {4}")
  @CsvSource({
    "6000, 100, 600, 160, 60",
    "6000, 5700, 600, 5760, 120",
    "6000, 5550, 600, 5610, 80",
    "6000, 5950, 600, 6000, 600",
    "90, 10, 25, 70, 60",
    "90, 70, 25, 90, 25"
  })
  @DisplayName("a retired decal fades out quickly, carrying on from where its fade was")
  void retired(final int maxAge, final int age, final int fade, final int life, final int newFade) {
    assertEquals(
        new FlatDecalParticle.Retirement(life, newFade),
        FlatDecalParticle.retired(maxAge, age, fade));
  }

  @ParameterizedTest(name = "life {0} at age {1} with fade {2}")
  @CsvSource({
    "6000, 100, 600",
    "6000, 5500, 600",
    "6000, 5700, 600",
    "6000, 5880, 600",
    "90, 10, 25"
  })
  @DisplayName("retiring never brings faded pixels back")
  void retiringNeverBringsPixelsBack(final int maxAge, final int age, final int fade) {
    final FlatDecalParticle.Retirement retired = FlatDecalParticle.retired(maxAge, age, fade);
    assertTrue(
        FlatDecalParticle.fadedAlpha(age, retired.maxAge(), retired.fadeTicks())
            <= FlatDecalParticle.fadedAlpha(age, maxAge, fade) + 2.0e-3F);
  }

  @ParameterizedTest(name = "{0} at ({1}, {2}, {3}) joins a 0.5 splat on UP at wetness {4}: {5}")
  @CsvSource({
    "UP, 0.0, 1.0, 0.0, 1.0, true",
    "UP, 0.29, 1.0, 0.0, 1.0, true",
    "UP, 0.31, 1.0, 0.0, 1.0, false",
    "UP, 0.2, 1.0, 0.2, 1.0, true",
    "UP, 0.25, 1.0, 0.25, 1.0, false",
    "UP, 0.0, 1.01, 0.0, 1.0, false",
    "UP, 0.0, 1.0005, 0.0, 1.0, true",
    "NORTH, 0.0, 1.0, 0.0, 1.0, false",
    "DOWN, 0.0, 1.0, 0.0, 1.0, false",
    "UP, 0.0, 1.0, 0.0, 0.99, false",
    "UP, 0.0, 1.0, 0.0, 0.0, false"
  })
  @DisplayName("fresh blood landing mostly on fresh blood on the same face joins it")
  void joins(
      final Direction face,
      final double x,
      final double y,
      final double z,
      final float wetness,
      final boolean joins) {
    assertEquals(
        joins,
        FlatDecalParticle.joins(
            Direction.UP, new Vec3d(0.0, 1.0, 0.0), 0.5, wetness, face, new Vec3d(x, y, z)));
  }

  @ParameterizedTest(name = "{0} grown by {1}: {2}")
  @CsvSource({
    "0.3, 0.4, 0.4123",
    "0.3, 0.0, 0.3",
    "0.9, 0.9, 1.0",
    "1.0, 0.2, 1.0",
    "0.2, 0.2, 0.2449",
    "0.2, 0.8, 0.8",
    "0.1, 1.4, 1.0"
  })
  @DisplayName("a joined patch grows by part of the new splat's area, up to a cap")
  void grown(final double half, final double incoming, final double expected) {
    assertEquals(expected, FlatDecalParticle.grown(half, incoming), 1.0e-4);
  }

  @ParameterizedTest(name = "age {0}, phase {1}: {2}")
  @CsvSource({
    "0, 0, true",
    "1, 0, false",
    "5, 0, true",
    "3, 2, true",
    "8, 2, true",
    "4, 2, false",
    "600, 0, true"
  })
  @DisplayName("a decal checks its surface on one tick in every five, offset by its phase")
  void due(final int age, final int phase, final boolean due) {
    assertEquals(due, FlatDecalParticle.recheckDue(age, phase));
  }

  @ParameterizedTest(name = "phase {0}")
  @ValueSource(ints = {0, 1, 2, 3, 4})
  @DisplayName("every phase checks exactly once in any window of five ticks")
  void oncePerWindow(final int phase) {
    for (int start = 0; start < 20; start++) {
      final int from = start;
      assertEquals(
          1,
          IntStream.range(from, from + FlatDecalParticle.RECHECK_TICKS)
              .filter(age -> FlatDecalParticle.recheckDue(age, phase))
              .count());
    }
  }

  @ParameterizedTest(name = "roll {0}: phase {1}")
  @CsvSource({"0, 0", "4, 4", "5, 0", "7, 2", "-1, 4"})
  @DisplayName("any random roll maps to a phase inside the window")
  void phase(final int roll, final int phase) {
    assertEquals(phase, FlatDecalParticle.recheckPhase(roll));
  }
}
