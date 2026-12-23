package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import java.util.OptionalInt;
import java.util.stream.IntStream;

record PowerBarRow(int left, int top) {

  static final int SLOT = PowerBarLook.SLOT_SIZE;
  static final int ICON = PowerBarLook.ICON_SIZE;
  static final int INSET = (SLOT - ICON) / 2;
  static final int GAP = 2;
  static final int WIDTH = PowerBar.SLOTS * (SLOT + GAP) - GAP;

  static PowerBarRow in(final SkillLayout layout) {
    return new PowerBarRow(layout.centre() - WIDTH / 2, layout.powerBarY());
  }

  int slotX(final int slot) {
    return left + slot * (SLOT + GAP);
  }

  OptionalInt at(final double mouseX, final double mouseY) {
    if (mouseY < top || mouseY >= top + SLOT) {
      return OptionalInt.empty();
    }
    return IntStream.range(0, PowerBar.SLOTS)
        .filter(slot -> mouseX >= slotX(slot) && mouseX < slotX(slot) + SLOT)
        .findFirst();
  }
}
