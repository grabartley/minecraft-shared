package com.grahambartley.shared.animation.api;

import com.google.common.collect.Sets;
import java.util.Set;

public record ClipPlay(
    Clip clip,
    ClipChannel channel,
    boolean held,
    int blendIn,
    int blendOut,
    int ticks,
    ClipHand hand,
    Set<ClipOption> options) {

  public static final int MIN_BLEND = 2;
  public static final int MAX_BLEND = 4;

  private static final int DEFAULT_BLEND = 3;

  public ClipPlay {
    if (outside(blendIn) || outside(blendOut)) {
      throw new IllegalArgumentException(
          "A clip blends over " + MIN_BLEND + " to " + MAX_BLEND + " ticks");
    }
    if (ticks < 0) {
      throw new IllegalArgumentException("A clip cannot last " + ticks + " ticks");
    }
    options = Set.copyOf(options);
  }

  public static ClipPlay once(final Clip clip, final ClipChannel channel) {
    return of(clip, channel, false);
  }

  public static ClipPlay held(final Clip clip, final ClipChannel channel) {
    return of(clip, channel, true);
  }

  public ClipPlay blending(final int in, final int out) {
    return new ClipPlay(clip, channel, held, in, out, ticks, hand, options);
  }

  public ClipPlay lasting(final int length) {
    return new ClipPlay(clip, channel, held, blendIn, blendOut, length, hand, options);
  }

  public ClipPlay with(final ClipHand holding) {
    return new ClipPlay(clip, channel, held, blendIn, blendOut, ticks, holding, options);
  }

  public ClipPlay afterBlend() {
    return with(ClipOption.WAITS_FOR_BLEND);
  }

  public ClipPlay followingLook() {
    return with(ClipOption.FOLLOWS_LOOK);
  }

  public ClipPlay keepingHeadStill() {
    return with(ClipOption.KEEPS_HEAD_STILL);
  }

  public ClipPlay keepingHandsStill() {
    return with(ClipOption.KEEPS_HANDS_STILL);
  }

  public boolean has(final ClipOption option) {
    return options.contains(option);
  }

  private ClipPlay with(final ClipOption option) {
    return new ClipPlay(
        clip, channel, held, blendIn, blendOut, ticks, hand, Sets.union(options, Set.of(option)));
  }

  private static ClipPlay of(final Clip clip, final ClipChannel channel, final boolean held) {
    return new ClipPlay(
        clip, channel, held, DEFAULT_BLEND, DEFAULT_BLEND, 0, ClipHand.AS_AUTHORED, Set.of());
  }

  private static boolean outside(final int blend) {
    return blend < MIN_BLEND || blend > MAX_BLEND;
  }
}
