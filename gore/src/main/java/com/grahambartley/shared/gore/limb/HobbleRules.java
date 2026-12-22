package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Gait;
import com.grahambartley.shared.gore.api.Hobble;
import java.util.Optional;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.Arm;

public final class HobbleRules {

  public record Cue(
      boolean oneLeg, boolean leftLeg, boolean upright, float limbSwing, boolean hurt) {

    public static Cue of(
        final BodyState body,
        final Arm natural,
        final boolean aloft,
        final EntityPose pose,
        final boolean riding,
        final float limbSwing,
        final int hurtTime) {
      return new Cue(
          LimbLosses.of(body, natural, aloft).contains(LimbLoss.ONE_LEG),
          !body.missing(BodyPart.LEFT_LEG),
          pose == EntityPose.STANDING && !riding,
          limbSwing,
          hurtTime > 0);
    }
  }

  private HobbleRules() {}

  public static Optional<Hobble> of(final Cue cue) {
    if (!cue.oneLeg() || !cue.upright()) {
      return Optional.empty();
    }
    final BodyPart leg = cue.leftLeg() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
    if (cue.hurt()) {
      return Optional.of(new Hobble(leg, Hobble.Motion.HURT));
    }
    return Optional.of(
        new Hobble(
            leg, Gait.of(cue.limbSwing()) == Gait.STILL ? Hobble.Motion.IDLE : Hobble.Motion.WALK));
  }
}
