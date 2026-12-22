package com.grahambartley.shared.gore.api;

public record Hobble(BodyPart standingLeg, Motion motion) {

  public enum Motion {
    IDLE,
    WALK,
    HURT
  }
}
