package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillPoolTest {

  private static final PointCurve CURVE = new PointCurve(10, 1.0);

  @Test
  @DisplayName("A plain pool is on, has no cap, no checks and revision 0")
  void defaults() {
    final SkillPool pool = SkillPool.builder(id("plain"), CURVE).register();
    assertTrue(pool.isEnabled(null));
    assertFalse(pool.isCapped());
    assertEquals(List.of(), pool.checks());
    assertEquals(0, pool.revision());
    assertEquals(CURVE, pool.curve(null));
    assertEquals(Optional.of(pool), SkillPool.find(id("plain")));
    assertTrue(SkillPool.all().contains(pool));
  }

  @Test
  @DisplayName("Every option is kept, with checks in the order they were added")
  void options() {
    final LearnCheck first = attempt -> Optional.empty();
    final LearnCheck second = attempt -> Optional.empty();
    final SkillPool pool =
        SkillPool.builder(id("full"), player -> CURVE)
            .enabledWhen(player -> false)
            .capped()
            .revision(4)
            .check(first)
            .check(second)
            .register();
    assertFalse(pool.isEnabled(null));
    assertTrue(pool.isCapped());
    assertEquals(4, pool.revision());
    assertEquals(List.of(first, second), pool.checks());
  }

  @Test
  @DisplayName("An id can be registered once")
  void twice() {
    SkillPool.builder(id("twice"), CURVE).register();
    final SkillPool.Builder again = SkillPool.builder(id("twice"), CURVE);
    assertThrows(IllegalStateException.class, again::register);
  }
}
