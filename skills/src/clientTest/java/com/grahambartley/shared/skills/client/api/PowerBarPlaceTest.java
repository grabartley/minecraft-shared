package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PowerBarPlaceTest {

  @Test
  @DisplayName("the default place is a column at the middle of the right edge")
  void rightEdge() {
    assertEquals(
        new PowerBarSpot(403, 65, false),
        PowerBarPlace.rightEdge().in(new PowerBarSpace(427, 240, 5, false, false)));
  }

  @Test
  @DisplayName("beside the hotbar the slots run right from it")
  void besideHotbar() {
    assertEquals(
        new PowerBarSpot(417, 338, true),
        PowerBarPlace.besideHotbar().in(new PowerBarSpace(640, 360, 5, false, false)));
  }

  @Test
  @DisplayName("beside the hotbar the slots clear the off hand slot and the attack indicator")
  void clearsWhatIsThere() {
    assertEquals(
        new PowerBarSpot(446, 338, true),
        PowerBarPlace.besideHotbar().in(new PowerBarSpace(640, 360, 5, true, false)));
    assertEquals(
        new PowerBarSpot(441, 338, true),
        PowerBarPlace.besideHotbar().in(new PowerBarSpace(640, 360, 5, false, true)));
  }

  @Test
  @DisplayName("with no room beside the hotbar the slots stand in a column above it")
  void noRoom() {
    assertEquals(
        new PowerBarSpot(403, 106, false),
        PowerBarPlace.besideHotbar().in(new PowerBarSpace(427, 240, 5, false, true)));
  }

  @ParameterizedTest
  @CsvSource({"37, 298", "0, 338"})
  @DisplayName("a raised place stands 3 pixels above what is taken and stays put while nothing is")
  void raised(final int taken, final int y) {
    assertEquals(
        new PowerBarSpot(417, y, true),
        PowerBarPlace.besideHotbar()
            .raisedBy(() -> taken)
            .in(new PowerBarSpace(640, 360, 5, false, false)));
  }

  @Test
  @DisplayName("a raised place at the edge is the middle of the height that is left")
  void raisedEdge() {
    assertEquals(
        new PowerBarSpot(456, 60, false),
        PowerBarPlace.rightEdge()
            .raisedBy(() -> 37)
            .in(new PowerBarSpace(480, 270, 5, false, false)));
  }
}
