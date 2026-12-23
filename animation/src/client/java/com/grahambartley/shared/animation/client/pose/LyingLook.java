package com.grahambartley.shared.animation.client.pose;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

public record LyingLook(float share, float lean, float pitch) {

  public static final LyingLook STANDING = new LyingLook(0.0F, 0.0F, 0.0F);

  private static final float FLAT = -90.0F;

  public static LyingLook of(final LivingEntity entity, final float tickDelta) {
    return entity.isFallFlying()
        ? STANDING
        : of(
            entity.getLeaningPitch(tickDelta),
            entity.isTouchingWater(),
            entity.getPitch(tickDelta));
  }

  static LyingLook of(final float share, final boolean tiltsWithLook, final float pitchDegrees) {
    final float laid = tiltsWithLook ? FLAT - pitchDegrees : FLAT;
    return new LyingLook(
        share,
        share * laid * MathHelper.RADIANS_PER_DEGREE,
        pitchDegrees * MathHelper.RADIANS_PER_DEGREE);
  }

  float standing() {
    return 1.0F - share;
  }

  float pitchFrom(final float headPitch) {
    return MathHelper.lerp(share, headPitch, pitch);
  }
}
