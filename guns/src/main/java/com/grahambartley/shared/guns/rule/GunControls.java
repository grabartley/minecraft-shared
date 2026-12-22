package com.grahambartley.shared.guns.rule;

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

  public static EmptyPress emptyPress(final boolean clickedDry, final boolean keyReloads) {
    return clickedDry && keyReloads ? EmptyPress.RELOAD : EmptyPress.CLICK;
  }
}
