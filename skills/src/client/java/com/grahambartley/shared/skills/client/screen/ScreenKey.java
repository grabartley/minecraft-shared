package com.grahambartley.shared.skills.client.screen;

final class ScreenKey {

  private boolean pressed;
  private boolean repeated;

  void press() {
    pressed = true;
  }

  void repeat() {
    repeated = true;
  }

  boolean takesEffect() {
    final boolean onlyHeld = repeated && !pressed;
    pressed = false;
    repeated = false;
    return !onlyHeld;
  }
}
