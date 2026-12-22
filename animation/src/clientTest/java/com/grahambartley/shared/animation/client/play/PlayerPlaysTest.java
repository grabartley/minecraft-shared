package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlayerPlaysTest {

  private static final FakeClips CLIPS = new FakeClips(false);

  private final PlayerPlays plays = new PlayerPlays();

  @Test
  @DisplayName("the higher channel wins the bones both move, whichever started last")
  void priority() {
    plays.start(FakeClips.once(FakeClips.SINK), 0.0, 0, PlayedBy.SERVER, CLIPS);
    plays.start(ClipPlay.held(FakeClips.RISE, ClipChannel.POSE), 0.0, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(-100.0F, FakeClips.shown(plays.pose(6.0, CLIPS), "body"));
    assertEquals(110.0F, FakeClips.shown(plays.pose(20.0, CLIPS), "body"));
  }

  @Test
  @DisplayName("channels that move different bones show together")
  void together() {
    plays.start(FakeClips.once(FakeClips.NOD), 0.0, 0, PlayedBy.SERVER, CLIPS);
    plays.start(ClipPlay.held(FakeClips.SINK, ClipChannel.POSE), 0.0, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(106.0F, FakeClips.shown(plays.pose(6.0, CLIPS), "head"));
    assertEquals(-100.0F, FakeClips.shown(plays.pose(6.0, CLIPS), "body"));
  }

  @Test
  @DisplayName("playing clips are listed from the lowest channel up")
  void listed() {
    plays.start(FakeClips.once(FakeClips.NOD), 0.0, 0, PlayedBy.SERVER, CLIPS);
    plays.start(ClipPlay.held(FakeClips.SINK, ClipChannel.POSE), 0.0, 0, PlayedBy.SERVER, CLIPS);
    assertEquals(
        List.of(FakeClips.SINK, FakeClips.NOD),
        plays.playing(1.0, CLIPS).stream().map(PlayingClip::play).map(ClipPlay::clip).toList());
  }

  @Test
  @DisplayName("a player is finished once every channel has blended out")
  void finished() {
    plays.start(FakeClips.once(FakeClips.NOD), 0.0, 0, PlayedBy.SERVER, CLIPS);
    plays.start(
        ClipPlay.held(FakeClips.SINK, ClipChannel.POSE).blending(2, 2),
        0.0,
        0,
        PlayedBy.SERVER,
        CLIPS);
    assertFalse(plays.finished(14.0, CLIPS));
    plays.stop(ClipChannel.ACTION.id(), 14.0, PlayedBy.SERVER, CLIPS);
    plays.stop(ClipChannel.POSE.id(), 20.0, PlayedBy.SERVER, CLIPS);
    assertFalse(plays.finished(21.0, CLIPS));
    assertTrue(plays.finished(22.0, CLIPS));
  }
}
