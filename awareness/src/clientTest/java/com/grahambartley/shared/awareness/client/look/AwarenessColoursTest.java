package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.level.AwarenessState;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AwarenessColoursTest {

  @ParameterizedTest
  @CsvSource({"CALM, 0xFFD83A", "SUSPICIOUS, 0xFFD83A", "SEARCHING, 0xF28A1E", "ALERTED, 0xE5382B"})
  void eachStateHasItsColour(final AwarenessState state, final String rgb) {
    assertEquals(Integer.decode(rgb), AwarenessColours.of(state));
  }

  @Test
  void suspiciousSearchingAndAlertedAreAllDifferent() {
    assertEquals(
        3,
        Arrays.stream(
                new AwarenessState[] {
                  AwarenessState.SUSPICIOUS, AwarenessState.SEARCHING, AwarenessState.ALERTED
                })
            .map(AwarenessColours::of)
            .distinct()
            .count());
  }

  @Test
  void splitsAColourIntoChannelsFromZeroToOne() {
    assertEquals(1.0F, AwarenessColours.red(0xFF8000));
    assertEquals(128 / 255.0F, AwarenessColours.green(0xFF8000));
    assertEquals(0.0F, AwarenessColours.blue(0xFF8000));
  }
}
