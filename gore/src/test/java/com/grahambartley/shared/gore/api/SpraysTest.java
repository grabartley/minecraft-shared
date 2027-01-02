package com.grahambartley.shared.gore.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SpraysTest {

  private static <T extends Entity> T at(final T entity, final double x, final double z) {
    when(entity.getX()).thenReturn(x);
    when(entity.getZ()).thenReturn(z);
    return entity;
  }

  @ParameterizedTest(name = "drawn from x {0} z {1}: {2}")
  @CsvSource({
    "3, 7, 0",
    "5, 5, 90",
    "7, 7, 180",
    "5, 9, -90",
    "4, 6, 45",
    "5, 7, NaN",
  })
  @DisplayName("blood flies straight away from whoever draws it, or any way from the same spot")
  void awayFromAnEntity(final double x, final double z, final float yaw) {
    final Entity victim = at(mock(Entity.class), 5.0, 7.0);
    assertEquals(yaw, Sprays.yaw(victim, at(mock(Entity.class), x, z)), 1.0E-4F);
  }

  @ParameterizedTest(name = "projectile {0}, attacker {1}: {2}")
  @CsvSource({"true, true, 0", "true, false, 0", "false, true, 90", "false, false, NaN"})
  @DisplayName("a blow throws blood away from what struck, then from who attacked")
  void awayFromABlow(final boolean projectile, final boolean attacker, final float yaw) {
    final LivingEntity victim = at(mock(LivingEntity.class), 5.0, 7.0);
    final Entity struck = at(mock(Entity.class), 3.0, 7.0);
    final Entity by = at(mock(Entity.class), 5.0, 5.0);
    final DamageSource source = mock(DamageSource.class);
    when(source.getSource()).thenReturn(projectile ? struck : null);
    when(source.getAttacker()).thenReturn(attacker ? by : null);
    assertEquals(yaw, Sprays.yaw(victim, source), 1.0E-4F);
  }
}
