package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import java.util.Optional;
import net.minecraft.util.Hand;

final class HandStance {

  record Held(GunSpec gun, ClipHand grip, int drawTicks, int aimTicks, Stance stance) {}

  private final Hand hand;
  private Optional<ClipPlay> pose = Optional.empty();
  private boolean holding;
  private boolean aimed;

  HandStance(final Hand hand) {
    this.hand = hand;
  }

  void follow(final Optional<Held> held, final boolean drawn, final ClipOutput output) {
    if (holding && (drawn || held.isEmpty())) {
      output.stop(GunChannels.move(hand));
      output.stop(GunChannels.action(hand));
      aimed = false;
    }
    holding = held.isPresent();
    pose(held.map(this::pose), output);
    held.flatMap(gun -> move(gun, drawn)).ifPresent(output::start);
    aimed = held.map(gun -> gun.stance().aimed()).orElse(false);
  }

  private void pose(final Optional<ClipPlay> next, final ClipOutput output) {
    if (next.equals(pose)) {
      return;
    }
    next.ifPresentOrElse(output::start, () -> output.stop(GunChannels.pose(hand)));
    pose = next;
  }

  private ClipPlay pose(final Held held) {
    final ClipPlay play =
        ClipPlay.held(held.gun().clip(held.stance().pose()), GunChannels.pose(hand))
            .blending(GunReadiness.RAISE_TICKS, GunReadiness.RAISE_TICKS)
            .with(held.grip());
    return held.stance().lowered() ? play : play.followingLook();
  }

  private Optional<ClipPlay> move(final Held gun, final boolean drawn) {
    if (drawn) {
      return Optional.of(over(gun, GunClip.DRAW, gun.drawTicks()));
    }
    if (gun.stance().aimed() == aimed) {
      return Optional.empty();
    }
    return gun.aimTicks() == 0
        ? Optional.empty()
        : Optional.of(
            over(gun, aimed ? GunClip.AIM_OUT : GunClip.AIM_IN, gun.aimTicks()).followingLook());
  }

  private ClipPlay over(final Held held, final GunClip move, final int ticks) {
    return ClipPlay.once(held.gun().clip(move), GunChannels.move(hand))
        .with(held.grip())
        .lasting(ticks);
  }
}
