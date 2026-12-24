package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestLanguages;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class PowerRefusalTest {

  @Test
  @DisplayName("A mod's own reason has a key in the mod's namespace")
  void ownReason() {
    assertEquals("power_refusal.test.no_blood", new PowerRefusal(id("no_blood")).translationKey());
  }

  @DisplayName("Every reason and the key category of the module have a text in every language")
  @ParameterizedTest
  @MethodSource("com.grahambartley.shared.skills.TestLanguages#all")
  void texts(final String language) {
    final Map<String, String> texts = TestLanguages.load(language);
    Stream.concat(
            Stream.of(
                    PowerRefusal.NO_POWER,
                    PowerRefusal.NOT_ON_BAR,
                    PowerRefusal.UNKNOWN_SLOT,
                    PowerRefusal.DEAD,
                    PowerRefusal.SPECTATOR,
                    PowerRefusal.COOLING_DOWN,
                    PowerRefusal.BUSY,
                    PowerRefusal.INTERRUPTED)
                .map(PowerRefusal::translationKey),
            Stream.of("key.categories.gb_skills"))
        .forEach(key -> assertTrue(texts.containsKey(key), key));
  }
}
