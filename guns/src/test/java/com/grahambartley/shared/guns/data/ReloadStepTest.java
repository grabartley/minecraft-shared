package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.animation.api.Clip;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReloadStepTest {

  private static final Identifier SEAT = Identifier.of("test", "seat");
  private static final Identifier SEAT_FOULED = Identifier.of("test", "seat_fouled");

  @Test
  @DisplayName("a step needs only a name, and does nothing by default")
  void defaults() {
    assertEquals(
        new ReloadStep(
            "ram", StepAction.NONE, false, Optional.empty(), Optional.empty(), Optional.empty()),
        ReloadStep.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"name\": \"ram\"}"))
            .getOrThrow());
  }

  @Test
  @DisplayName("a step reads its action, chamber rule, sounds and clip")
  void full() {
    final String json =
        "{\"name\": \"rack\", \"action\": \"chamber\", \"only_when_chamber_empty\": true,"
            + " \"sound\": \"test:seat\", \"fouled_sound\": \"test:seat_fouled\", \"clip\": \"test:pistol#rack\"}";
    assertEquals(
        new ReloadStep(
            "rack",
            StepAction.CHAMBER,
            true,
            Optional.of(SEAT),
            Optional.of(SEAT_FOULED),
            Optional.of(new Clip(Identifier.of("test", "pistol"), "rack"))),
        ReloadStep.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
  }

  @ParameterizedTest(name = "fouled {0}, fouled sound {1}: {2}")
  @CsvSource({"false, true, test:seat", "true, true, test:seat_fouled", "true, false, test:seat"})
  @DisplayName("a fouled gun plays the fouled sound when the step has one")
  void sound(final boolean fouled, final boolean hasFouled, final String sound) {
    final ReloadStep step =
        new ReloadStep(
            "seat",
            StepAction.SEAT_ROUND,
            false,
            Optional.of(SEAT),
            hasFouled ? Optional.of(SEAT_FOULED) : Optional.empty(),
            Optional.empty());
    assertEquals(Optional.of(Identifier.of(sound)), step.sound(fouled));
  }

  @Test
  @DisplayName("the charge step is named charge and plays the charge sound")
  void charge() {
    final ReloadStep step = ReloadStep.charge(Optional.of(SEAT));
    assertEquals(ReloadStep.CHARGE, step.name());
    assertEquals(StepAction.NONE, step.action());
    assertEquals(Optional.of(SEAT), step.sound(true));
  }
}
