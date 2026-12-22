package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.api.Spray;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import net.minecraft.client.option.ParticlesMode;

public record BloodBurst(
    int drops,
    double height,
    double speed,
    double spread,
    boolean allAround,
    int pools,
    SplatterLook look) {

  static final BloodBurst NONE = new BloodBurst(0, 0.0, 0.0, 0.0, false, 0, SplatterLook.HIDDEN);

  public static BloodBurst of(
      final GoreLevel gore, final ParticlesMode particles, final Spray spray) {
    final SplatterLook look = SplatterLook.of(gore);
    if (!look.drawn() || particles == ParticlesMode.MINIMAL || spray.drops() == 0) {
      return NONE;
    }
    final int share = (gore == GoreLevel.FULL ? 2 : 1) * (particles == ParticlesMode.ALL ? 2 : 1);
    return new BloodBurst(
        Math.max(1, spray.drops() * share / 4),
        spray.height(),
        spray.speed(),
        spray.spread(),
        spray.allAround(),
        spray.pools(),
        look);
  }
}
