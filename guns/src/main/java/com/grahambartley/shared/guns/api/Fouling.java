package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.rule.Wear;

public enum Fouling {
  CLEAN,
  FOULED,
  CHOKED;

  public static Fouling of(final GunStats stats, final int wear) {
    return Wear.of(stats).fouling(wear);
  }
}
