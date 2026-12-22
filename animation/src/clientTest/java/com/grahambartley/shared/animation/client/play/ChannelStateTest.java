package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChannelStateTest {

  private static final FakeClips CLIPS = new FakeClips(false);
  private static final double START = 1000.0;
  private static final float STEP = 0.25F;
  private static final float MOST_PER_STEP = 210.0F / 4.0F * STEP;

  private final ChannelState channel = new ChannelState();

  @ParameterizedTest
  @CsvSource({"0, 0", "1, 25.25", "2, 51", "4, 104", "10, 110", "12, 55", "14, 0", "50, 0"})
  @DisplayName("a clip blends in from rest, plays, and blends out after its last frame")
  void once(final double elapsed, final float shown) {
    channel.start(FakeClips.once(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(shown, shown(START + elapsed), 1e-3F);
  }

  @Test
  @DisplayName("nothing ever snaps, however clips cut into each other")
  void neverSnaps() {
    channel.start(FakeClips.held(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    float before = shown(START);
    for (int step = 1; step <= 200; step++) {
      final double now = START + step * STEP;
      if (step == 6 || step == 60) {
        channel.start(FakeClips.once(FakeClips.SINK), now, 0, PlayedBy.SERVER, CLIPS);
      } else if (step == 10 || step == 120) {
        channel.start(FakeClips.held(FakeClips.RISE), now, 0, PlayedBy.SERVER, CLIPS);
      } else if (step == 13 || step == 130) {
        channel.stop(now, PlayedBy.SERVER, CLIPS);
      }
      final float after = shown(now);
      final float moved = Math.abs(after - before);
      final int at = step;
      assertTrue(moved <= MOST_PER_STEP, () -> "moved " + moved + " at step " + at);
      before = after;
    }
    assertEquals(0.0F, before);
  }

  @Test
  @DisplayName("a held clip goes on until it is stopped, then blends out")
  void heldUntilStopped() {
    channel.start(FakeClips.held(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(110.0F, shown(START + 500));
    assertFalse(channel.finished(START + 500, CLIPS));
    channel.stop(START + 500, PlayedBy.SERVER, CLIPS);
    assertEquals(55.0F, shown(START + 502));
    assertFalse(channel.finished(START + 503, CLIPS));
    assertTrue(channel.finished(START + 504, CLIPS));
  }

  @Test
  @DisplayName("holding the clip that is already held does not start it over")
  void heldAgain() {
    channel.start(FakeClips.held(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    channel.start(FakeClips.held(FakeClips.RISE), START + 6, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(108.0F, shown(START + 8));
  }

  @Test
  @DisplayName("a clip that began before it was seen is picked up where it is")
  void joinedLate() {
    channel.start(FakeClips.once(FakeClips.RISE), START, 7, PlayedBy.SERVER, CLIPS);
    assertEquals(107.0F, shown(START));
    assertEquals(0.35F, channel.playing(START, CLIPS).orElseThrow().seconds(), 1e-5F);
  }

  @Test
  @DisplayName("a clip that ended before it was seen shows nothing")
  void joinedTooLate() {
    channel.start(FakeClips.once(FakeClips.RISE), START, 400, PlayedBy.SERVER, CLIPS);
    assertEquals(0.0F, shown(START));
    assertTrue(channel.playing(START, CLIPS).isEmpty());
    assertTrue(channel.finished(START, CLIPS));
  }

  @Test
  @DisplayName("a clip is no longer playing while it blends out")
  void playing() {
    channel.start(FakeClips.once(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(FakeClips.RISE, channel.playing(START + 10, CLIPS).orElseThrow().play().clip());
    assertTrue(channel.playing(START + 11, CLIPS).isEmpty());
    assertFalse(channel.finished(START + 13, CLIPS));
    assertTrue(channel.finished(START + 14, CLIPS));
  }

  @Test
  @DisplayName("the server stops the clip it started, and leaves one this client started since")
  void serverStop() {
    channel.start(FakeClips.once(FakeClips.SINK), START, 0, PlayedBy.SERVER, CLIPS);
    channel.start(FakeClips.held(FakeClips.RISE), START + 2, 0, PlayedBy.THIS_CLIENT, CLIPS);
    channel.stop(START + 3, PlayedBy.SERVER, CLIPS);
    assertEquals(110.0F, shown(START + 12));
    channel.start(FakeClips.held(FakeClips.SINK), START + 12, 0, PlayedBy.SERVER, CLIPS);
    channel.stop(START + 20, PlayedBy.SERVER, CLIPS);
    assertEquals(0.0F, shown(START + 24));
  }

  @Test
  @DisplayName("a held clip belongs to whoever asked for it last")
  void heldAgainByTheOther() {
    channel.start(FakeClips.held(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    channel.start(FakeClips.held(FakeClips.RISE), START + 6, 0, PlayedBy.THIS_CLIENT, CLIPS);
    channel.stop(START + 7, PlayedBy.SERVER, CLIPS);
    assertEquals(110.0F, shown(START + 12));
    channel.stop(START + 12, PlayedBy.THIS_CLIENT, CLIPS);
    assertEquals(0.0F, shown(START + 16));
  }

  @Test
  @DisplayName("this client can stop a clip the server started")
  void clientStop() {
    channel.start(FakeClips.held(FakeClips.RISE), START, 0, PlayedBy.SERVER, CLIPS);
    channel.stop(START + 12, PlayedBy.THIS_CLIENT, CLIPS);
    assertEquals(0.0F, shown(START + 16));
  }

  private float shown(final double now) {
    return FakeClips.shown(channel.pose(now, CLIPS), "body");
  }
}
