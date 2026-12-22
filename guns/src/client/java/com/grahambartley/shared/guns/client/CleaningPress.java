package com.grahambartley.shared.guns.client;

final class CleaningPress {

  private boolean cleaned;

  void tick(final boolean pressed, final boolean cleaning) {
    cleaned = pressed && (cleaned || cleaning);
  }

  boolean spent() {
    return cleaned;
  }
}
