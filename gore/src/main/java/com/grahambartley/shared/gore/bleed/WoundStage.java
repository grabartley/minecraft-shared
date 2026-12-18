package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.body.LostPart;

public enum WoundStage {
  FRESH,
  CLOSED;

  public static WoundStage of(final LostPart lost, final long now) {
    return lost.bleeding(now) ? FRESH : CLOSED;
  }
}
