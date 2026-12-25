package com.grahambartley.shared.guns.control;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class HeldSlotTest {

  @Test
  @DisplayName("the first item seen counts as a change, the same item in the same slot does not")
  void firstSeen() {
    final HeldSlot held = new HeldSlot();
    assertTrue(held.changed(0, TestItems.PISTOL));
    assertFalse(held.changed(0, TestItems.PISTOL));
  }

  @Test
  @DisplayName("another slot or another item counts as a change")
  void slotOrItem() {
    final HeldSlot held = new HeldSlot();
    held.changed(0, TestItems.PISTOL);
    assertTrue(held.changed(1, TestItems.PISTOL));
    assertTrue(held.changed(1, TestItems.SUPPRESSOR));
  }

  @Test
  @DisplayName("after forgetting, the same item counts as a change again")
  void forget() {
    final HeldSlot held = new HeldSlot();
    held.changed(0, TestItems.PISTOL);
    held.forget();
    assertTrue(held.changed(0, TestItems.PISTOL));
  }
}
