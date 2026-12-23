package com.grahambartley.shared.skills.api;

import java.util.Optional;
import net.minecraft.entity.LivingEntity;

public interface PowerEffect {

  PowerEffectType<?> type();

  PowerAim aim(PowerUse use);

  default Optional<PowerAim> again(final PowerUse use) {
    return Optional.empty();
  }

  default void carriedOver(final LivingEntity user) {}

  default void ended(final LivingEntity user, final PowerEnd why) {}
}
