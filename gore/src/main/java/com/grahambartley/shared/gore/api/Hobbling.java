package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.limb.HobbleRules;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;

public final class Hobbling {

  private Hobbling() {}

  public static Optional<Hobble> of(final LivingEntity entity, final float limbSwing) {
    return HobbleRules.of(
        HobbleRules.Cue.of(
            Bodies.state(entity),
            Hands.natural(entity),
            LimbPenalties.aloft(entity),
            entity.getPose(),
            entity.hasVehicle(),
            limbSwing,
            entity.hurtTime));
  }
}
