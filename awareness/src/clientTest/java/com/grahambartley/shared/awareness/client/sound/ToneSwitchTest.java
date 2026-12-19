package com.grahambartley.shared.awareness.client.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.client.sound.ToneSwitch.Step;
import org.junit.jupiter.api.Test;

class ToneSwitchTest {

  private final ToneSwitch tone = new ToneSwitch();

  @Test
  void startsOnceWhenWanted() {
    assertEquals(Step.START, tone.next(true, false, 0));
    assertEquals(Step.NOTHING, tone.next(true, true, 1));
    assertEquals(Step.NOTHING, tone.next(true, true, 500));
  }

  @Test
  void staysQuietWhileNotWanted() {
    assertEquals(Step.NOTHING, tone.next(false, false, 0));
    assertEquals(Step.NOTHING, tone.next(false, false, 1));
  }

  @Test
  void stopsOnceWhenNoLongerWanted() {
    tone.next(true, false, 0);
    assertEquals(Step.STOP, tone.next(false, true, 5));
    assertEquals(Step.NOTHING, tone.next(false, false, 6));
  }

  @Test
  void triesAgainAtMostOnceASecondWhileTheSoundIsNotPlaying() {
    assertEquals(Step.START, tone.next(true, false, 100));
    assertEquals(Step.NOTHING, tone.next(true, false, 101));
    assertEquals(Step.NOTHING, tone.next(true, false, 100 + ToneSwitch.RETRY_TICKS - 1));
    assertEquals(Step.START, tone.next(true, false, 100 + ToneSwitch.RETRY_TICKS));
    assertEquals(Step.NOTHING, tone.next(true, false, 100 + ToneSwitch.RETRY_TICKS + 1));
  }

  @Test
  void startsAgainStraightAwayAfterAStop() {
    tone.next(true, false, 0);
    tone.next(false, false, 1);
    assertEquals(Step.START, tone.next(true, false, 2));
  }

  @Test
  void startsAfreshAfterAReset() {
    tone.next(true, false, 0);
    tone.reset();
    assertEquals(Step.START, tone.next(true, false, 1));
  }
}
