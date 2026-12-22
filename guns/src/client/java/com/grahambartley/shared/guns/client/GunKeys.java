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

  static final Set<Condition> CONDITIONS = Set.of(Conditions.inWorld(), HOLDING_GUN);

  private GunKeys() {}

  static KeyBinding register(final KeyBinding key) {
    return Controls.register(key, CONDITIONS.toArray(Condition[]::new));
  }

  static boolean holdingGun() {
    return HOLDING_GUN.holds(Controls.situation());
  }
}
