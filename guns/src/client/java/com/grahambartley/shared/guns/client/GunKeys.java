package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.guns.item.GunItem;
import java.util.Set;
import net.minecraft.client.option.KeyBinding;

public final class GunKeys {

  public static final String CATEGORY = "key.categories.gb_guns";

  static final Condition HOLDING_GUN = Conditions.holdingItem(GunItem.class);
  static final Condition GUN_IN_MAIN_HAND = Conditions.holdingInMainHand(GunItem.class);

  static final Set<Condition> CONDITIONS = Set.of(Conditions.inWorld(), HOLDING_GUN);
  static final Set<Condition> MAIN_HAND_CONDITIONS = Set.of(Conditions.inWorld(), GUN_IN_MAIN_HAND);

  private GunKeys() {}

  static KeyBinding register(final KeyBinding key) {
    return register(key, CONDITIONS);
  }

  static KeyBinding register(final KeyBinding key, final Set<Condition> conditions) {
    return Controls.register(key, conditions.toArray(Condition[]::new));
  }

  static boolean holdingGun() {
    return HOLDING_GUN.holds(Controls.situation());
  }
}
