package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.data.TriggerControls;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GunControlsTest {

  @ParameterizedTest(name = "gun in other hand {0}, main two-handed {1}, other two-handed {2}: {3}")
  @CsvSource({
    "true, false, false, true",
    "false, false, false, false",
    "true, true, false, false",
    "true, false, true, false",
    "true, true, true, false"
  })
  @DisplayName("two guns are held when each hand has a one-handed gun")
  void dual(
      final boolean offHandGun,
      final boolean mainTwoHanded,
      final boolean offTwoHanded,
      final boolean dual) {
    assertEquals(dual, GunControls.dual(offHandGun, mainTwoHanded, offTwoHanded));
  }

  @ParameterizedTest(name = "dual {0}, blocked {1}, jammed {2}, fireable {3}, can reload {4}: {5}")
  @CsvSource({
    "true, false, false, true, false, FIRE_OFF_HAND",
    "true, false, true, false, true, FIRE_OFF_HAND",
    "false, false, false, true, false, AIM",
    "false, false, false, true, true, AIM",
    "false, false, false, false, false, AIM",
    "false, false, false, false, true, HANDLE",
    "false, false, true, false, false, HANDLE",
    "false, true, false, true, false, HANDLE"
  })
  @DisplayName(
      "use fires the other gun when two are held, aims a ready gun, and reloads or clears one"
          + " that needs it")
  void mainUse(
      final boolean dual,
      final boolean blocked,
      final boolean jammed,
      final boolean fireable,
      final boolean canReload,
      final GunControls.MainUse use) {
    assertEquals(use, GunControls.mainUse(dual, blocked, jammed, fireable, canReload));
  }

  @ParameterizedTest(name = "gun in main hand {0}, dual {1}, off hand {2}: {3}")
  @CsvSource({
    "true, true, true, true",
    "true, true, false, false",
    "true, false, false, true",
    "true, false, true, false",
    "false, false, true, true"
  })
  @DisplayName("use works the off-hand gun of two one-handed guns, else the main hand gun")
  void useReaches(
      final boolean mainGun, final boolean dual, final boolean offHand, final boolean reaches) {
    assertEquals(reaches, GunControls.useReaches(mainGun, dual, offHand));
  }

  @ParameterizedTest(name = "gun {0}, dual {1}, blocked {2}, using an item {3}: {4}")
  @CsvSource({
    "true, false, false, false, true",
    "false, false, false, false, false",
    "true, true, false, false, false",
    "true, false, true, false, false",
    "true, false, false, true, false"
  })
  @DisplayName("only a lone gun in the main hand, free to fire and not busy, can be aimed")
  void aimable(
      final boolean gun,
      final boolean dual,
      final boolean blocked,
      final boolean usingItem,
      final boolean aimable) {
    assertEquals(aimable, GunControls.aimable(gun, dual, blocked, usingItem));
  }

  @ParameterizedTest(name = "clicked dry {0}, may reload {1}: {2}")
  @CsvSource({
    "false, true, CLICK",
    "true, true, RELOAD",
    "false, false, CLICK",
    "true, false, CLICK"
  })
  @DisplayName("an empty gun clicks dry, and a second press starts a reload")
  void emptyPress(
      final boolean clickedDry, final boolean mayReload, final GunControls.EmptyPress press) {
    assertEquals(press, GunControls.emptyPress(clickedDry, mayReload));
  }

  @ParameterizedTest(name = "{0}, jammed {1}: hold clears {2}, press clears {3}")
  @CsvSource({
    "HOLD, true, true, false",
    "HOLD, false, false, false",
    "PRESS, true, false, true",
    "PRESS, false, false, false"
  })
  @DisplayName("a jam is cleared by holding or by one press, as the gun says")
  void clears(
      final TriggerControls controls,
      final boolean jammed,
      final boolean holdClears,
      final boolean pressClears) {
    assertEquals(holdClears, GunControls.holdClears(controls, jammed));
    assertEquals(pressClears, GunControls.pressClears(controls, jammed));
  }

  @ParameterizedTest(name = "{0}, off hand {1}, fireable {2}: {3}")
  @CsvSource({
    "PRESS, true, false, true",
    "PRESS, true, true, false",
    "PRESS, false, false, false",
    "HOLD, true, false, false",
    "HOLD, false, false, false"
  })
  @DisplayName("only a press gun in the other hand that cannot fire takes use as a single press")
  void usePresses(
      final TriggerControls controls,
      final boolean offHand,
      final boolean fireable,
      final boolean presses) {
    assertEquals(presses, GunControls.usePresses(controls, offHand, fireable));
  }

  @ParameterizedTest(name = "may clear {0}, clearing {1}: {2}")
  @CsvSource({
    "true, false, CLEAR",
    "false, false, CLICK",
    "true, true, IGNORE",
    "false, true, IGNORE"
  })
  @DisplayName("a press starts one clear, and only clicks for a holder who may not clear")
  void jamPress(final boolean mayClear, final boolean clearing, final GunControls.JamPress press) {
    assertEquals(press, GunControls.jamPress(mayClear, clearing));
  }

  @ParameterizedTest(name = "{0}, cycles {1}: {2}")
  @CsvSource({"HOLD, true, true", "HOLD, false, false", "PRESS, true, true", "PRESS, false, true"})
  @DisplayName("a press gun waits for use to be let go after any shot, so a held key is one press")
  void holdsAfterShot(final TriggerControls controls, final boolean cycles, final boolean holds) {
    assertEquals(holds, GunControls.holdsAfterShot(controls, cycles));
  }
}
