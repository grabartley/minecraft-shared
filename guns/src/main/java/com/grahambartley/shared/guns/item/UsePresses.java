package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloader;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.PerHolder;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

final class UsePresses {

  private static final PerHolder<LivingEntity, ItemStack> CLICKED_DRY = new PerHolder<>();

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
    final boolean clicked = CLICKED_DRY.get(holder).filter(dry -> dry == gun).isPresent();
    if (GunControls.emptyPress(clicked, true) == GunControls.EmptyPress.RELOAD
        && Reloader.canStart(holder, hand, gun)) {
      forget(holder);
      return reload(holder, hand, resolved);
    }
    GunActions.dryClick(holder, hand, resolved.spec());
    CLICKED_DRY.put(holder, gun);
    return GunHolds.Hold.TRIGGER;
  }

  static void forget(final LivingEntity holder) {
    CLICKED_DRY.remove(holder);
  }

  private static GunHolds.Hold reload(
      final LivingEntity holder, final Hand hand, final ResolvedGun resolved) {
    if (!resolved.stats().flag(GunStat.KEY_RELOADS)) {
      return GunHolds.Hold.RELOAD;
    }
    KeyedReloads.start(holder, hand);
    return GunHolds.Hold.TRIGGER;
  }
}
