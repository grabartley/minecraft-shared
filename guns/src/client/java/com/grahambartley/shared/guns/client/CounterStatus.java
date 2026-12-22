package com.grahambartley.shared.guns.client;

enum CounterStatus {
  READY,
  LOW,
  PRESS_RELOAD,
  HOLD_USE,
  EMPTY;

  static CounterStatus of(
      final boolean empty, final boolean low, final boolean keyReloads, final boolean useReloads) {
    if (!empty) {
      return low ? LOW : READY;
    }
    if (keyReloads) {
      return PRESS_RELOAD;
    }
    return useReloads ? HOLD_USE : EMPTY;
  }
}
