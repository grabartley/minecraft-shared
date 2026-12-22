package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.guns.Guns;
import net.minecraft.util.Hand;

public final class GunChannels {

  private static final int MOVE_PRIORITY =
      (ClipChannel.POSE.priority() + ClipChannel.ACTION.priority()) / 2;

  private static final ClipChannel MAIN_POSE = channel("main_pose", ClipChannel.POSE.priority());
  private static final ClipChannel OFF_POSE = channel("off_pose", ClipChannel.POSE.priority());
  private static final ClipChannel MAIN_MOVE = channel("main_move", MOVE_PRIORITY);
  private static final ClipChannel OFF_MOVE = channel("off_move", MOVE_PRIORITY);
  private static final ClipChannel MAIN_ACTION =
      channel("main_action", ClipChannel.ACTION.priority());
  private static final ClipChannel OFF_ACTION =
      channel("off_action", ClipChannel.ACTION.priority());

  private GunChannels() {}

  public static ClipChannel pose(final Hand hand) {
    return hand == Hand.MAIN_HAND ? MAIN_POSE : OFF_POSE;
  }

  public static ClipChannel move(final Hand hand) {
    return hand == Hand.MAIN_HAND ? MAIN_MOVE : OFF_MOVE;
  }

  public static ClipChannel action(final Hand hand) {
    return hand == Hand.MAIN_HAND ? MAIN_ACTION : OFF_ACTION;
  }

  private static ClipChannel channel(final String name, final int priority) {
    return new ClipChannel(Guns.id(name), priority);
  }
}
