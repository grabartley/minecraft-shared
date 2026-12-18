package com.grahambartley.shared.gore.settings;

import java.util.Arrays;
import java.util.Optional;

public enum GoreSetting {
  ENABLED("enabled", true, 0, 1),
  PLAYERS_MAIMED("playersMaimed", true, 0, 1),
  SEVER_CHANCE("severChance", false, 0, 100),
  STRONG_BLOW("strongBlow", false, 1, 100),
  MASSIVE_BLOW("massiveBlow", false, 1, 100),
  BADLY_HURT("badlyHurt", false, 0, 100),
  BLEED_SECONDS("bleedSeconds", false, 0, 600),
  BLEED_PULSE_SECONDS("bleedPulseSeconds", false, 1, 60);

  private final String key;
  private final boolean flag;
  private final int min;
  private final int max;

  GoreSetting(final String key, final boolean flag, final int min, final int max) {
    this.key = key;
    this.flag = flag;
    this.min = min;
    this.max = max;
  }

  public String key() {
    return key;
  }

  public boolean flag() {
    return flag;
  }

  public int min() {
    return min;
  }

  public int max() {
    return max;
  }

  public int clamp(final int value) {
    return Math.clamp(value, min, max);
  }

  public String shown(final int value) {
    return flag ? Boolean.toString(value != 0) : Integer.toString(value);
  }

  public static Optional<GoreSetting> byKey(final String key) {
    return Arrays.stream(values()).filter(setting -> setting.key.equals(key)).findFirst();
  }
}
