package com.grahambartley.shared.gore.spray;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Spray;
import java.util.Optional;

public final class SprayRules {

  private SprayRules() {}

  public static Optional<Spray> onHit(final boolean bleeds, final Blow blow) {
    return bleeds && blow.shot() ? Optional.of(Spray.SHOT) : Optional.empty();
  }

  public static Spray onSever(final boolean bleeds) {
    return bleeds ? Spray.SEVER : Spray.NONE;
  }

  public static float entryShare(final double hitY, final double feetY, final double height) {
    return height <= 0.0 ? Float.NaN : (float) Math.clamp((hitY - feetY) / height, 0.0, 1.0);
  }

  public static float sprayYaw(final double dx, final double dz) {
    if (dx == 0.0 && dz == 0.0) {
      return Float.NaN;
    }
    return (float) Math.toDegrees(Math.atan2(dz, dx));
  }
}
