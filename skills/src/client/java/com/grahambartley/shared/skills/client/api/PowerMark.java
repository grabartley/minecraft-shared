package com.grahambartley.shared.skills.client.api;

import java.util.Objects;

public record PowerMark(int tint, int slotTint, String text, int textColour) {

  public static final int NO_TINT = 0xFFFFFF;
  public static final PowerMark NONE = new PowerMark(NO_TINT, NO_TINT, "", 0xFFFFFF);

  public PowerMark {
    Objects.requireNonNull(text, "text");
  }

  public static PowerMark tinted(final int tint) {
    return NONE.withTint(tint);
  }

  public PowerMark withTint(final int colour) {
    return new PowerMark(colour, slotTint, text, textColour);
  }

  public PowerMark withSlotTint(final int colour) {
    return new PowerMark(tint, colour, text, textColour);
  }

  public PowerMark withText(final String shown, final int colour) {
    return new PowerMark(tint, slotTint, shown, colour);
  }
}
