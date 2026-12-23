package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class KeyLabelTest {

  @ParameterizedTest
  @CsvSource({"r,R", "., .", "F5,F5", "Button 4,B4", "Left Shift,LS", "Keypad 12,K1", "Space,SP"})
  @DisplayName("a key's name is cut to two letters that still tell the keys apart")
  void shortens(final String name, final String label) {
    assertEquals(label, KeyLabel.shortened(name));
  }
}
