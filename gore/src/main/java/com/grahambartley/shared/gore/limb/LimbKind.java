package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.Arm;

public enum LimbKind {
  ARM,
  LEG;

  public List<BodyPart> parts(final Arm natural) {
    final boolean right = natural == Arm.RIGHT;
    return this == ARM
        ? List.of(BodyPart.arm(right), BodyPart.arm(!right))
        : List.of(BodyPart.leg(right), BodyPart.leg(!right));
  }

  public static List<BodyPart> limbs(final Arm natural) {
    return Stream.concat(ARM.parts(natural).stream(), LEG.parts(natural).stream()).toList();
  }

  public static Optional<LimbKind> of(final BodyPart part) {
    return switch (part) {
      case RIGHT_ARM, LEFT_ARM -> Optional.of(ARM);
      case RIGHT_LEG, LEFT_LEG -> Optional.of(LEG);
      case HEAD -> Optional.empty();
    };
  }
}
