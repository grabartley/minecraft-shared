package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VolleyHitsTest {

  @ParameterizedTest(name = "{0} pellets of {1}: {2} in one blow, knocks {3}")
  @CsvSource({
    "8, 2.0, 16.0, true",
    "4, 2.0, 8.0, true",
    "3, 2.0, 6.0, false",
    "1, 0.5, 0.5, false"
  })
  @DisplayName("every pellet on one creature adds into a single blow")
  void sums(final int pellets, final double each, final double blow, final boolean knocks) {
    final VolleyHits<String> hits = new VolleyHits<>();
    for (int i = 0; i < pellets; i++) {
      hits.land("vampire", each, new Vec3d(i, 0, 0), false);
    }
    final VolleyHits.Struck<String> struck = hits.struck().iterator().next();
    assertEquals(1, hits.struck().size());
    assertEquals(pellets, struck.pellets());
    assertEquals(blow, struck.damage(), 1.0E-9);
    assertEquals(new Vec3d(0, 0, 0), struck.first());
    assertEquals(knocks, struck.knocks(4));
  }

  @Test
  @DisplayName(
      "each creature gets its own blow, in the order first struck, and spent pellets count nothing")
  void eachCreature() {
    final VolleyHits<String> hits = new VolleyHits<>();
    hits.land("hunter", 2.0, Vec3d.ZERO, false);
    hits.land("vampire", 2.0, Vec3d.ZERO, false);
    hits.land("hunter", 1.0, Vec3d.ZERO, false);
    hits.land("bat", 0.0, Vec3d.ZERO, false);
    assertEquals(
        List.of("hunter", "vampire"),
        hits.struck().stream().map(VolleyHits.Struck::target).toList());
    assertEquals(3.0, hits.struck().iterator().next().damage(), 1.0E-9);
  }

  @Test
  @DisplayName("a volley that only lands spent pellets struck nothing")
  void empty() {
    final VolleyHits<String> hits = new VolleyHits<>();
    assertTrue(hits.isEmpty());
    hits.land("bat", -1.0, Vec3d.ZERO, false);
    assertTrue(hits.isEmpty());
    hits.land("bat", 1.0, Vec3d.ZERO, false);
    assertFalse(hits.isEmpty());
  }

  @Test
  @DisplayName("one pellet to the head makes the whole blow a headshot")
  void head() {
    final VolleyHits<String> hits = new VolleyHits<>();
    hits.land("vampire", 2.0, Vec3d.ZERO, false);
    hits.land("vampire", 2.0, Vec3d.ZERO, true);
    hits.land("vampire", 2.0, Vec3d.ZERO, false);
    hits.land("hunter", 2.0, Vec3d.ZERO, false);
    assertEquals(
        List.of(true, false), hits.struck().stream().map(VolleyHits.Struck::head).toList());
  }
}
