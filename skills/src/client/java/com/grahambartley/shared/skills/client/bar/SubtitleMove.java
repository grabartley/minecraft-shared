package com.grahambartley.shared.skills.client.bar;

public record SubtitleMove(int left, int up) {

  static final SubtitleMove NONE = new SubtitleMove(0, 0);
}
