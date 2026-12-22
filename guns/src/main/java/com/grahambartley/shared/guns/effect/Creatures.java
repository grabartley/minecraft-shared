package com.grahambartley.shared.guns.effect;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.math.Box;

public final class Creatures {

  private Creatures() {}

  public static boolean counts(final Entity entity, final LivingEntity holder) {
    return entity instanceof LivingEntity living
        && living != holder
        && living.isAlive()
        && !living.isSpectator()
        && !(living instanceof ArmorStandEntity);
  }

  static List<LivingEntity> near(
      final LivingEntity holder, final Box box, final Predicate<LivingEntity> found) {
    return holder
        .getWorld()
        .getEntitiesByClass(
            LivingEntity.class, box, living -> counts(living, holder) && found.test(living));
  }
}
