package com.grahambartley.shared.skills.client.api;

public record PowerBarSpot(int x, int y, boolean across) {

  public int slotX(final int slot) {
    return across ? x + slot * PowerBarLook.SLOT_SIZE : x;
  }

  public int slotY(final int slot) {
    return across ? y : y + slot * PowerBarLook.SLOT_SIZE;
  }
}
