package com.grahambartley.shared.guns.client.api;

import com.grahambartley.shared.guns.client.CounterRoom;

public final class GunHud {

  private GunHud() {}

  public static int counterHeightOnRight() {
    return CounterRoom.onRight();
  }
}
