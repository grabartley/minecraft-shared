package com.grahambartley.shared.awareness.client.hud;

public record HudParts(boolean wedges, boolean markers) {

  public static HudParts of(
      final boolean hudHidden,
      final boolean debugScreen,
      final boolean wedgesOn,
      final boolean markersOn) {
    final boolean hidden = hudHidden || debugScreen;
    return new HudParts(!hidden && wedgesOn, !hidden && markersOn);
  }

  public boolean any() {
    return wedges || markers;
  }
}
