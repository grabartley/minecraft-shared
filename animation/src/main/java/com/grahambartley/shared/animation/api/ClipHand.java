package com.grahambartley.shared.animation.api;

import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

public enum ClipHand {
  AS_AUTHORED,
  MAIN,
  OFF,
  ONLY_MAIN,
  ONLY_OFF;

  public static ClipHand of(final Hand hand) {
    return hand == Hand.MAIN_HAND ? MAIN : OFF;
  }

  public static ClipHand only(final Hand hand) {
    return hand == Hand.MAIN_HAND ? ONLY_MAIN : ONLY_OFF;
  }

  public boolean oneArm() {
    return this == ONLY_MAIN || this == ONLY_OFF;
  }

  public Arm arm(final Arm mainArm) {
    return switch (this) {
      case AS_AUTHORED -> Arm.RIGHT;
      case MAIN, ONLY_MAIN -> mainArm;
      case OFF, ONLY_OFF -> mainArm.getOpposite();
    };
  }
}
