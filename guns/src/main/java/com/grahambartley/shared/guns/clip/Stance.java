package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.guns.data.GunClip;

public record Stance(
    boolean sprinting, boolean aimed, boolean walking, boolean steady, boolean empty) {

  GunClip pose() {
    if (sprinting) {
      return GunClip.SPRINT;
    }
    if (aimed && steady) {
      return GunClip.STEADY;
    }
    if (walking) {
      return aimed ? GunClip.AIMED_WALK : GunClip.HIP_WALK;
    }
    if (empty) {
      return aimed ? GunClip.EMPTY_AIMED_IDLE : GunClip.EMPTY_HIP_IDLE;
    }
    return aimed ? GunClip.AIMED_IDLE : GunClip.HIP_IDLE;
  }
}
