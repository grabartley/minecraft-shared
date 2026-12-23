package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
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

  @Test
  @DisplayName("Power checks and costs are kept in one order, the order they were added")
  void powerOptions() {
    final PowerCheck check = (player, use) -> Optional.empty();
    final PowerCost cost =
        new PowerCost() {
          @Override
          public Optional<PowerRefusal> check(final ServerPlayerEntity player, final PowerUse use) {
            return Optional.empty();
          }

          @Override
          public void take(final ServerPlayerEntity player, final PowerUse use) {}
        };
    final CooldownCut cut = (player, use) -> List.of(0.5);
    final SkillPool pool =
        SkillPool.builder(id("powers"), CURVE)
            .powerCost(cost)
            .powerCheck(check)
            .cooldownCut(cut)
            .barOrder(0, 1, 2, 3, 4)
            .register();
    assertEquals(List.of(cost, check), pool.powerChecks());
    assertEquals(List.of(cut), pool.cooldownCuts());
    assertEquals(PowerBar.IN_ORDER, pool.barOrder());
  }

  @Test
  @DisplayName("The bar fills from the second slot unless the mod names every slot once")
  void barOrder() {
    final SkillPool.Builder builder = SkillPool.builder(id("order"), CURVE);
    assertThrows(IllegalArgumentException.class, () -> builder.barOrder(0, 1, 2, 3));
    assertThrows(IllegalArgumentException.class, () -> builder.barOrder(0, 1, 2, 3, 3));
    assertThrows(IllegalArgumentException.class, () -> builder.barOrder(1, 2, 3, 4, 5));
    assertEquals(List.of(1, 2, 3, 4, 0), builder.register().barOrder());
  }

  @Test
  @DisplayName("No power is free unless the mod says so, for each power on its own")
  void free() {
    assertFalse(SkillPool.builder(id("priced"), CURVE).register().isFree(null, id("a")));
    final SkillPool pool =
        SkillPool.builder(id("free"), CURVE)
            .freeWhen((player, skill) -> skill.equals(id("a")))
            .register();
    assertTrue(pool.isFree(null, id("a")));
    assertFalse(pool.isFree(null, id("b")));
  }
}
