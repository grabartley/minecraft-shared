package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.PieceFate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PieceLifeTest {

  @ParameterizedTest(name = "age {0}, {1}: alpha {2}, scale {3}, crumbling {4}, over {5}")
  @CsvSource({
    "0, FADES, 1.0, 1.0, false, false",
    "1159, FADES, 1.0, 1.0, false, false",
    "1180, FADES, 0.5, 1.0, false, false",
    "1200, FADES, 0.0, 1.0, false, true",
    "0, CRUMBLES, 1.0, 1.0, false, false",
    "59, CRUMBLES, 1.0, 1.0, false, false",
    "60, CRUMBLES, 1.0, 1.0, true, false",
    "70, CRUMBLES, 1.0, 0.5, true, false",
    "80, CRUMBLES, 0.0, 0.0, false, true"
  })
  @DisplayName(
      "a fading piece lies a minute and fades, a crumbling one crumbles after three seconds")
  void life(
      final int age,
      final PieceFate fate,
      final float alpha,
      final float scale,
      final boolean crumbling,
      final boolean over) {
    assertEquals(new PieceLife(alpha, scale, crumbling, over), PieceLife.at(age, fate));
  }
}
