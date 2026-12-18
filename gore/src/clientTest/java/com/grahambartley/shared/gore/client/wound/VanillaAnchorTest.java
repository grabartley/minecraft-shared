package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VanillaAnchorTest {

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "HEAD, BODY",
    "RIGHT_ARM, BODY",
    "LEFT_ARM, BODY",
    "RIGHT_LEG, RIGHT_LEG",
    "LEFT_LEG, LEFT_LEG"
  })
  @DisplayName("neck and shoulder wounds ride on the body, hip wounds beside their own leg")
  void anchor(final BodyPart part, final VanillaAnchor anchor) {
    assertEquals(anchor, VanillaAnchor.of(part));
  }
}
