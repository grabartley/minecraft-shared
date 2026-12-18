package com.grahambartley.shared.gore.client.option;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum GoreLevel {
  FULL,
  REDUCED,
  OFF;

  public static final String OPTION_KEY = "grahambartley_gore.client.gore";
  public static final String TOOLTIP_KEY = OPTION_KEY + ".tooltip";

  public String id() {
    return name().toLowerCase(Locale.ROOT);
  }

  public String translationKey() {
    return OPTION_KEY + "." + id();
  }

  public static Optional<GoreLevel> byId(final String id) {
    return Arrays.stream(values()).filter(level -> level.id().equals(id)).findFirst();
  }
}
