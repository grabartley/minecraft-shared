package com.grahambartley.shared.skills.client.api;

import java.util.function.IntSupplier;

@FunctionalInterface
public interface PowerBarPlace {

  int EDGE = 2;

  int RAISED_GAP = 3;

  PowerBarSpot in(PowerBarSpace space);

  default PowerBarPlace raisedBy(final IntSupplier taken) {
    return space -> {
      final int height = taken.getAsInt();
      return in(height > 0 ? space.withoutBottom(height + RAISED_GAP) : space);
    };
  }

  static PowerBarPlace rightEdge() {
    return space ->
        new PowerBarSpot(
            space.width() - PowerBarLook.SLOT_SIZE - EDGE,
            (space.height() - space.slots() * PowerBarLook.SLOT_SIZE) / 2,
            false);
  }

  static PowerBarPlace besideHotbar() {
    return space -> {
      final int hotbarHalf = 91;
      final int gap = 6;
      final int offHand = space.offHandOnRight() ? 29 : 0;
      final int indicator = space.indicatorOnRight() ? 24 : 0;
      final int size = PowerBarLook.SLOT_SIZE;
      final int left = space.width() / 2 + hotbarHalf + gap + offHand + indicator;
      final int bottom = space.height() - size;
      return left + space.slots() * size <= space.width() - EDGE
          ? new PowerBarSpot(left, bottom, true)
          : new PowerBarSpot(
              space.width() - size - EDGE, bottom - EDGE - space.slots() * size, false);
    };
  }
}
