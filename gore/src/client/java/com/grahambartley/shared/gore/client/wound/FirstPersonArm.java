package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.List;

public final class FirstPersonArm {

  private FirstPersonArm() {}

  public static List<LimbPass> passes(final List<LimbPass> limbs, final BodyPart arm) {
    return limbs.stream().filter(pass -> pass.parts().contains(arm)).toList();
  }

  public static boolean showsLimb(
      final List<LimbPass> limbs,
      final BodyPart arm,
      final boolean invisible,
      final boolean scoping) {
    return !invisible && !scoping && !passes(limbs, arm).isEmpty();
  }
}
