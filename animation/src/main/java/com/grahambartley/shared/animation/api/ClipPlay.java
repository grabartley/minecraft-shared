package com.grahambartley.shared.animation.api;

public record ClipPlay(
    Clip clip,
    ClipChannel channel,
    boolean held,
    int blendIn,
    int blendOut,
    int ticks,
    boolean waitsForBlend,
    boolean followsLook,
    ClipHand hand) {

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
  }

  public static ClipPlay once(final Clip clip, final ClipChannel channel) {
    return of(clip, channel, false);
  }

  public static ClipPlay held(final Clip clip, final ClipChannel channel) {
    return of(clip, channel, true);
  }

  public ClipPlay blending(final int in, final int out) {
    return new ClipPlay(clip, channel, held, in, out, ticks, waitsForBlend, followsLook, hand);
  }

  public ClipPlay lasting(final int length) {
    return new ClipPlay(
        clip, channel, held, blendIn, blendOut, length, waitsForBlend, followsLook, hand);
  }

  public ClipPlay afterBlend() {
    return new ClipPlay(clip, channel, held, blendIn, blendOut, ticks, true, followsLook, hand);
  }

  public ClipPlay followingLook() {
    return new ClipPlay(clip, channel, held, blendIn, blendOut, ticks, waitsForBlend, true, hand);
  }

  public ClipPlay with(final ClipHand holding) {
    return new ClipPlay(
        clip, channel, held, blendIn, blendOut, ticks, waitsForBlend, followsLook, holding);
  }

  private static ClipPlay of(final Clip clip, final ClipChannel channel, final boolean held) {
    return new ClipPlay(
        clip, channel, held, DEFAULT_BLEND, DEFAULT_BLEND, 0, false, false, ClipHand.AS_AUTHORED);
  }

  private static boolean outside(final int blend) {
    return blend < MIN_BLEND || blend > MAX_BLEND;
  }
}
