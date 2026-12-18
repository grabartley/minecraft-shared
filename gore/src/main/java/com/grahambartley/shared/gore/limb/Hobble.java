package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.BodyPart;

public record Hobble(BodyPart standingLeg, Motion motion) {

  public enum Motion {
    IDLE,
    WALK,
    HURT
  }
}
