package com.grahambartley.shared.skills.client.screen;

final class ScreenKey {

  private boolean pressed;

  void press() {
    pressed = true;
  }

  boolean takePress() {
    final boolean taken = pressed;
    pressed = false;
    return taken;
  }

  boolean opens(final boolean bindingPressed, final boolean onTheMouse) {
    final boolean fresh = takePress() || onTheMouse;
    return bindingPressed && fresh;
  }
}
