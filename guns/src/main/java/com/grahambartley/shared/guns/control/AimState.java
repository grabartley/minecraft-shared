package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.AimProgress;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;

public final class AimState {

  private Object holder;
  private final HeldSlot held = new HeldSlot();
  private boolean wanted;
  private boolean raising;
  private boolean steady;
  private int raised;
  private int ticks;

  public void want(final boolean wanted) {
    this.wanted = wanted;
  }

  public void steady(final boolean steady) {
    this.steady = steady;
  }

  public boolean steadying() {
    return steady && raising;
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

  public boolean raising() {
    return raising;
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
    steady = false;
    held.forget();
    raising = false;
    raised = 0;
    return lowered;
  }

  public boolean advance(final PlayerEntity player) {
    if (held.changed(player.getInventory().selectedSlot, player.getMainHandStack().getItem())) {
      raised = 0;
    }
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    raising =
        wanted
            && gun.isPresent()
            && HeldGuns.aimable(player)
            && GunReadiness.sprintReady(player, gun.get().stats());
    gun.ifPresent(found -> ticks = HeldGuns.aimTicks(found));
    raised = gun.isPresent() ? AimProgress.step(raised, raising, ticks) : 0;
    return raising || raised > 0;
  }
}
