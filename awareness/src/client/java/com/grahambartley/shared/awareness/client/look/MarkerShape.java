package com.grahambartley.shared.awareness.client.look;

import com.grahambartley.shared.awareness.level.AwarenessState;

public enum MarkerShape {
  NONE,
  DIAMOND,
  QUESTION,
  EXCLAMATION;

  public static MarkerShape of(final AwarenessState state) {
    return switch (state) {
      case CALM -> NONE;
      case SUSPICIOUS -> DIAMOND;
      case SEARCHING -> QUESTION;
      case ALERTED -> EXCLAMATION;
    };
  }
}
