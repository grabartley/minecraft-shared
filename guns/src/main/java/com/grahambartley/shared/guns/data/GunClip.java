package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.util.StringIdentifiable;
import org.jetbrains.annotations.Nullable;

public enum GunClip implements StringIdentifiable {
  HIP_IDLE("hip_idle", null),
  AIMED_IDLE("aimed_idle", HIP_IDLE),
  EMPTY_HIP_IDLE("empty_hip_idle", HIP_IDLE),
  EMPTY_AIMED_IDLE("empty_aimed_idle", AIMED_IDLE),
  STEADY("steady", AIMED_IDLE),
  HIP_WALK("hip_walk", HIP_IDLE),
  AIMED_WALK("aimed_walk", AIMED_IDLE),
  SPRINT("sprint", null),
  DRAW("draw", null),
  AIM_IN("aim_in", null),
  AIM_OUT("aim_out", null),
  HIP_FIRE("hip_fire", null),
  AIMED_FIRE("aimed_fire", HIP_FIRE),
  PARTIAL_RELOAD("partial_reload", null),
  EMPTY_RELOAD("empty_reload", PARTIAL_RELOAD),
  DRY_CLICK("dry_click", null),
  JAM("jam", null),
  CLEAR("clear", null),
  INSPECT("inspect", null),
  BASH("bash", null),
  CLEAN("clean", null);

  public static final Codec<GunClip> CODEC = StringIdentifiable.createCodec(GunClip::values);

  private final String key;
  @Nullable private final GunClip standIn;

  GunClip(final String key, @Nullable final GunClip standIn) {
    this.key = key;
    this.standIn = standIn;
  }

  public Optional<GunClip> standIn() {
    return Optional.ofNullable(standIn);
  }

  @Override
  public String asString() {
    return key;
  }
}
