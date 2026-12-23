package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerMarkTest {

  @Test
  @DisplayName("Each part of a mark is set on its own and leaves the others")
  void parts() {
    assertEquals(
        new PowerMark(0x112233, 0x445566, "2", 0x778899),
        PowerMark.tinted(0x112233).withSlotTint(0x445566).withText("2", 0x778899));
    assertEquals(
        new PowerMark(0x112233, PowerMark.NO_TINT, "", 0xFFFFFF),
        PowerMark.NONE.withTint(0x112233));
  }
}
