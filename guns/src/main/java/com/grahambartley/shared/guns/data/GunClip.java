package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum GunClip implements StringIdentifiable {
  HIP_IDLE("hip_idle"),
  AIMED_IDLE("aimed_idle"),
  EMPTY_HIP_IDLE("empty_hip_idle"),
  EMPTY_AIMED_IDLE("empty_aimed_idle"),
  STEADY("steady"),
  HIP_WALK("hip_walk"),
  AIMED_WALK("aimed_walk"),
  SPRINT("sprint"),
  DRAW("draw"),
  AIM_IN("aim_in"),
  AIM_OUT("aim_out"),
  HIP_FIRE("hip_fire"),
  AIMED_FIRE("aimed_fire"),
  PARTIAL_RELOAD("partial_reload"),
  EMPTY_RELOAD("empty_reload"),
  LOAD_ROUND("load_round"),
  DRY_CLICK("dry_click"),
  JAM("jam"),
  CLEAR("clear"),
  INSPECT("inspect"),
  BASH("bash"),
  CLEAN("clean");

  public static final Codec<GunClip> CODEC = StringIdentifiable.createCodec(GunClip::values);

  private final String key;

  GunClip(final String key) {
    this.key = key;
  }

  @Override
  public String asString() {
    return key;
  }
}
