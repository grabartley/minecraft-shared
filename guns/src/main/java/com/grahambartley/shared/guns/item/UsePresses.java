package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.state.GunComponents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

final class UsePresses {

  private UsePresses() {}

  static GunHolds.Hold press(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final ResolvedGun resolved) {
    if (GunComponents.state(gun).jammed()) {
      PressedClears.press(holder, hand, gun, resolved.spec());
      return GunHolds.Hold.TRIGGER;
    }
    if (KeyedReloads.reloading(holder)) {
      return GunHolds.Hold.TRIGGER;
    }
    if (GunControls.emptyPress(
            DryClicks.clicked(holder, hand, gun), Reloader.canStart(holder, hand, gun))
        == GunControls.EmptyPress.CLICK) {
      DryClicks.click(holder, hand, gun, resolved.spec());
      return GunHolds.Hold.TRIGGER;
    }
    DryClicks.forget(holder, hand);
    if (!resolved.stats().flag(GunStat.KEY_RELOADS)) {
      return GunHolds.Hold.RELOAD;
    }
    KeyedReloads.start(holder, hand);
    return GunHolds.Hold.TRIGGER;
  }
}
