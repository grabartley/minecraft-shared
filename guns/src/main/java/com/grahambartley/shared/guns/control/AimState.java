package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.AimProgress;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;

public final class AimState {

  private Object holder;
  private int slot = -1;
  private Item item;
  private boolean wanted;
  private int raised;
  private int ticks;

  public void want(final boolean wanted) {
    this.wanted = wanted;
  }

  public boolean wanted() {
    return wanted;
  }

  public double share() {
    return AimProgress.share(raised, ticks);
  }

  public boolean raised() {
    return raised > 0;
  }

  public boolean active() {
    return wanted || raised > 0;
  }

  public boolean follow(final Object holder) {
    if (holder == this.holder) {
      return false;
    }
    this.holder = holder;
    final boolean lowered = wanted;
    wanted = false;
    slot = -1;
    item = null;
    raised = 0;
    return lowered;
  }

  public boolean advance(final PlayerEntity player) {
    final int selected = player.getInventory().selectedSlot;
    final Item held = player.getMainHandStack().getItem();
    if (selected != slot || held != item) {
      slot = selected;
      item = held;
      raised = 0;
    }
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    final boolean raising =
        wanted
            && gun.isPresent()
            && HeldGuns.aimable(player)
            && GunReadiness.sprintReady(player, gun.get().stats());
    gun.ifPresent(found -> ticks = HeldGuns.aimTicks(found));
    raised = gun.isPresent() ? AimProgress.step(raised, raising, ticks) : 0;
    return raising || raised > 0;
  }
}
