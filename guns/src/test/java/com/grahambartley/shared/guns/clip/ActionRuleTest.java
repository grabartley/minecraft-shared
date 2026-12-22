package com.grahambartley.shared.guns.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.data.GunClip;
import java.util.Optional;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ActionRuleTest {

  private static final ClipPlay PLAY =
      ClipPlay.once(
          new Clip(Identifier.of("test", "pistol"), "action"), GunChannels.action(Hand.MAIN_HAND));

  @ParameterizedTest
  @CsvSource({
    "DRY_CLICK, PARTIAL_RELOAD, false",
    "DRY_CLICK, CLEAR, false",
    "INSPECT, EMPTY_RELOAD, false",
    "BASH, PARTIAL_RELOAD, false",
    "BASH, CLEAN, false",
    "DRY_CLICK, INSPECT, true",
    "BASH, INSPECT, true",
    "INSPECT, HIP_FIRE, true",
    "HIP_FIRE, PARTIAL_RELOAD, true",
    "AIMED_FIRE, PARTIAL_RELOAD, true",
    "JAM, PARTIAL_RELOAD, true",
    "PARTIAL_RELOAD, PARTIAL_RELOAD, true",
    "CLEAR, JAM, true",
    "CLEAN, INSPECT, true"
  })
  @DisplayName("a click, an inspection or a bash never cuts into a reload, a clear or a cleaning")
  void interrupts(final GunClip next, final GunClip running, final boolean interrupts) {
    assertEquals(interrupts, ActionRule.interrupts(next, Optional.of(running)));
  }

  @ParameterizedTest
  @EnumSource(GunClip.class)
  @DisplayName("every action plays when nothing else is running")
  void nothingRunning(final GunClip next) {
    assertTrue(ActionRule.interrupts(next, Optional.empty()));
  }

  @ParameterizedTest
  @CsvSource({
    "HIP_FIRE, 2, true",
    "AIMED_FIRE, 2, true",
    "DRY_CLICK, 2, true",
    "JAM, 2, true",
    "BASH, 2, false",
    "INSPECT, 3, false",
    "EMPTY_RELOAD, 3, false"
  })
  @DisplayName("sharp actions blend in as fast as they can, and shots point where the player looks")
  void timed(final GunClip action, final int blendIn, final boolean followsLook) {
    final ClipPlay play = ActionRule.timed(action, PLAY);
    assertEquals(blendIn, play.blendIn());
    assertEquals(followsLook, play.has(ClipOption.FOLLOWS_LOOK));
  }
}
