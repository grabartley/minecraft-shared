package com.grahambartley.shared.guns.rule;

import com.grahambartley.shared.guns.data.TriggerControls;

public final class GunControls {

  public enum MainUse {
    FIRE_OFF_HAND,
    AIM,
    HANDLE
  }

  public enum EmptyPress {
    CLICK,
    RELOAD
  }

  public enum JamPress {
    CLICK,
    CLEAR,
    IGNORE
  }

  private GunControls() {}

  public static boolean dual(
      final boolean offHandGun, final boolean mainTwoHanded, final boolean offTwoHanded) {
    return offHandGun && !mainTwoHanded && !offTwoHanded;
  }

  public static MainUse mainUse(
      final boolean dual,
      final boolean blocked,
      final boolean jammed,
      final boolean fireable,
      final boolean canReload) {
    if (dual) {
      return MainUse.FIRE_OFF_HAND;
    }
    if (blocked || jammed || !fireable && canReload) {
      return MainUse.HANDLE;
    }
    return MainUse.AIM;
  }

  public static boolean useReaches(
      final boolean mainGun, final boolean dual, final boolean offHand) {
    return !mainGun || dual == offHand;
  }

  public static boolean aimable(
      final boolean mainGun, final boolean dual, final boolean blocked, final boolean usingItem) {
    return mainGun && !dual && !blocked && !usingItem;
  }

  public static EmptyPress emptyPress(final boolean clickedDry, final boolean mayReload) {
    return clickedDry && mayReload ? EmptyPress.RELOAD : EmptyPress.CLICK;
  }

  public static boolean holdClears(final TriggerControls controls, final boolean jammed) {
    return jammed && controls == TriggerControls.HOLD;
  }

  public static boolean pressClears(final TriggerControls controls, final boolean jammed) {
    return jammed && controls == TriggerControls.PRESS;
  }

  public static boolean usePresses(
      final TriggerControls controls, final boolean offHand, final boolean fireable) {
    return controls == TriggerControls.PRESS && offHand && !fireable;
  }

  public static boolean holdsAfterShot(final TriggerControls controls, final boolean cycles) {
    return cycles || controls == TriggerControls.PRESS;
  }

  public static JamPress jamPress(final boolean mayClear, final boolean clearing) {
    if (clearing) {
      return JamPress.IGNORE;
    }
    return mayClear ? JamPress.CLEAR : JamPress.CLICK;
  }
}
