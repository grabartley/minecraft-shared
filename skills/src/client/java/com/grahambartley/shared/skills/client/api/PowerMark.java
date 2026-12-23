package com.grahambartley.shared.skills.client.api;

import java.util.Objects;

public record PowerMark(int tint, String text, int textColour) {

  public static final int NO_TINT = 0xFFFFFF;
  public static final PowerMark NONE = new PowerMark(NO_TINT, "", 0xFFFFFF);

  public PowerMark {
    Objects.requireNonNull(text, "text");
  }

  public static PowerMark tinted(final int tint) {
    return new PowerMark(tint, "", 0xFFFFFF);
  }

  public PowerMark withText(final String shown, final int colour) {
    return new PowerMark(tint, shown, colour);
  }
}
