package com.grahambartley.shared.config.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigAccessTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("an operator can edit")
  void operator() {
    assertTrue(ConfigAccess.canEdit(true, false));
  }

  @Test
  @DisplayName("the singleplayer owner can edit with cheats off")
  void owner() {
    assertTrue(ConfigAccess.canEdit(false, true));
  }

  @Test
  @DisplayName("a LAN guest who is not an operator cannot edit")
  void lanGuest() {
    assertFalse(ConfigAccess.canEdit(false, false));
  }

  @Test
  @DisplayName("the read only reason says who can edit and the level is vanilla's operator level")
  void reason() {
    assertEquals(2, ConfigAccess.OPERATOR_LEVEL);
    assertEquals(
        "Only operators can change world settings", ConfigAccess.readOnlyReason().getString());
  }
}
