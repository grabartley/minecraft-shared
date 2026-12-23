package com.grahambartley.shared.skills.api;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

public final class PowerUse {

  private final LivingEntity user;
  private final Identifier skillId;
  private final Power power;
  private final PowerHeading heading;
  private final Optional<Object> choice;

  private PowerUse(
      final LivingEntity user,
      final Identifier skillId,
      final Power power,
      final PowerHeading heading,
      final Optional<Object> choice) {
    this.user = Objects.requireNonNull(user, "user");
    this.skillId = Objects.requireNonNull(skillId, "skillId");
    this.power = Objects.requireNonNull(power, "power");
    this.heading = Objects.requireNonNull(heading, "heading");
    this.choice = Objects.requireNonNull(choice, "choice");
  }

  public static PowerUse by(final LivingEntity user, final Identifier skillId, final Power power) {
    return new PowerUse(user, skillId, power, PowerHeading.NONE, Optional.empty());
  }

  public PowerUse withHeading(final PowerHeading direction) {
    return new PowerUse(user, skillId, power, direction, choice);
  }

  public PowerUse withChoice(final Object chosen) {
    return new PowerUse(user, skillId, power, heading, Optional.of(chosen));
  }

  public LivingEntity user() {
    return user;
  }

  public Identifier skillId() {
    return skillId;
  }

  public Power power() {
    return power;
  }

  public PowerHeading heading() {
    return heading;
  }

  public <T> Optional<T> choice(final Class<T> type) {
    return choice.filter(type::isInstance).map(type::cast);
  }
}
