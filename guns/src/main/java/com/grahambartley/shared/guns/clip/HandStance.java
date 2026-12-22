package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunClips;
import java.util.Optional;
import net.minecraft.util.Hand;

final class HandStance {

  record Held(GunClips clips, ClipHand grip, int drawTicks, int aimTicks, Stance stance) {}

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
    pose(held.flatMap(this::pose), output);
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

  private Optional<ClipPlay> pose(final Held gun) {
    return gun.clips()
        .find(gun.stance().pose())
        .map(clip -> ClipPlay.held(clip, GunChannels.pose(hand)).with(gun.grip()))
        .map(play -> gun.stance().sprinting() ? play : play.followingLook());
  }

  private Optional<ClipPlay> move(final Held gun, final boolean drawn) {
    if (drawn) {
      return gun.clips()
          .find(GunClip.DRAW)
          .map(
              clip ->
                  ClipPlay.once(clip, GunChannels.move(hand))
                      .with(gun.grip())
                      .lasting(gun.drawTicks()));
    }
    if (gun.stance().aimed() == aimed) {
      return Optional.empty();
    }
    return gun.clips()
        .find(aimed ? GunClip.AIM_OUT : GunClip.AIM_IN)
        .map(
            clip ->
                ClipPlay.once(clip, GunChannels.move(hand))
                    .with(gun.grip())
                    .lasting(gun.aimTicks())
                    .followingLook());
  }
}
