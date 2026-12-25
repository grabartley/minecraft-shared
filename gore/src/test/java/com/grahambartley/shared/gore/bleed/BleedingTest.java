package com.grahambartley.shared.gore.bleed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.settings.GoreSetting;
import com.grahambartley.shared.gore.settings.GoreSettings;
import net.fabricmc.fabric.api.util.TriState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BleedingTest {

  @ParameterizedTest(name = "{0}s: {1} ticks")
  @CsvSource({"60, 1200", "20, 400", "0, 0"})
  @DisplayName("a wound bleeds for the bleed time")
  void bleedTicks(final int seconds, final int ticks) {
    assertEquals(
        ticks, Bleeding.bleedTicks(GoreSettings.DEFAULT.with(GoreSetting.BLEED_SECONDS, seconds)));
  }

  @ParameterizedTest(name = "hook {0}, bloodless {1}: bleeds {2}")
  @CsvSource({
    "DEFAULT, false, true",
    "DEFAULT, true, false",
    "TRUE, true, true",
    "TRUE, false, true",
    "FALSE, false, false",
    "FALSE, true, false"
  })
  @DisplayName("a body bleeds unless it is bloodless, and a hook overrides either way")
  void bleeds(final TriState hooked, final boolean bloodless, final boolean bleeds) {
    assertEquals(bleeds, Bleeding.bleeds(hooked, bloodless));
  }

  @ParameterizedTest(name = "cut at 100, now {0}, every {1}s: pulse {2}")
  @CsvSource({
    "100, 3, false",
    "159, 3, false",
    "160, 3, true",
    "220, 3, true",
    "221, 3, false",
    "120, 1, true",
    "90, 3, false"
  })
  @DisplayName("a bleed takes its toll once every pulse after the cut, never on the cut itself")
  void pulses(final long now, final int seconds, final boolean pulse) {
    assertEquals(pulse, Bleeding.pulses(100L, now, seconds));
  }

  @ParameterizedTest(name = "health {0} loses {1}")
  @CsvSource({"20, 1", "3, 1", "2.5, 0.5", "2, 0", "1, 0", "0.5, 0"})
  @DisplayName("a body loses half a heart a pulse and never drops below one heart from bleeding")
  void healthLoss(final float health, final float loss) {
    assertEquals(loss, Bleeding.healthLoss(health), 1.0e-6F);
  }

  @ParameterizedTest(name = "health {0} loses {1} to a sear")
  @CsvSource({"20, 2", "3, 2", "2, 1", "1.5, 0.5", "1, 0"})
  @DisplayName("a sear costs a heart but never kills, so a body bled down to one heart survives it")
  void searLoss(final float health, final float loss) {
    assertEquals(loss, Bleeding.searLoss(health), 1.0e-6F);
  }

  @ParameterizedTest(name = "second cut at {0}")
  @CsvSource({"130", "260"})
  @DisplayName("after a second cut the toll is counted from that cut, not from the first")
  void secondCutRestartsThePulse(final long second) {
    final BodyState body =
        BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 100L, 1200).cut(BodyPart.RIGHT_LEG, second, 1200);
    assertTrue(Bleeding.pulses(body.lastCutAt(), second + 60L, 3));
    assertFalse(Bleeding.pulses(body.lastCutAt(), 160L, 3), "the first cut's pulse is gone");
  }
}
