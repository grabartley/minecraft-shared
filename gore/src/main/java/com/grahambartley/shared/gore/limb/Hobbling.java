package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.Bodies;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;

public final class Hobbling {

  private Hobbling() {}

  public static Optional<Hobble> of(final LivingEntity entity, final float limbSwing) {
    return HobbleRules.of(
        HobbleRules.Cue.of(
            Bodies.state(entity),
            Handedness.natural(entity),
            LimbPenalties.aloft(entity),
            entity.getPose(),
            entity.hasVehicle(),
            limbSwing,
            entity.hurtTime));
  }

  public static boolean hobbles(final LivingEntity entity) {
    return of(entity, 0.0F).isPresent();
  }
}
