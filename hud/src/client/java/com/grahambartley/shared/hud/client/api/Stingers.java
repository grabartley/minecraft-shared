package com.grahambartley.shared.hud.client.api;

import com.grahambartley.shared.hud.client.stinger.StingerHud;

public final class Stingers {

  private Stingers() {}

  public static void play(final Stinger stinger) {
    StingerHud.play(stinger);
  }

  public static boolean isPlaying() {
    return StingerHud.isPlaying();
  }
}
