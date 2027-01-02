package com.grahambartley.shared.hud.client.stinger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.grahambartley.shared.hud.client.api.Stinger;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

@ExtendWith(MinecraftBootstrapExtension.class)
class StingerPlaybackTest {

  private static final long FRAME = 10;
  private static final SoundEvent FIRST = SoundEvents.ENTITY_PLAYER_LEVELUP;
  private static final SoundEvent SECOND = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;

  private final SoundManager sounds = mock(SoundManager.class);
  private long now = 5_000;
  private final StingerPlayback playback = new StingerPlayback(() -> now);

  private static Stinger lasting(final double seconds, final SoundEvent tune) {
    return Stinger.lasting(seconds).withTune(tune);
  }

  private void pass(final long millis, final boolean paused) {
    now += millis;
    playback.advance(paused);
  }

  private double seconds() {
    return playback.motion().orElseThrow().seconds();
  }

  private long millisUntilOver() {
    final long from = now;
    while (playback.isPlaying()) {
      pass(FRAME, false);
    }
    return now - from;
  }

  private List<SoundInstance> played(final int count) {
    final ArgumentCaptor<SoundInstance> tunes = ArgumentCaptor.forClass(SoundInstance.class);
    verify(sounds, times(count)).play(tunes.capture());
    return tunes.getAllValues();
  }

  @Test
  void playsItsTuneOnceAndEndsOnTime() {
    playback.start(lasting(3.0, FIRST), sounds);
    assertEquals(3000, millisUntilOver());
    assertEquals(FIRST.getId(), played(1).getFirst().getId());
    verify(sounds, never()).stop(any(SoundInstance.class));
  }

  @Test
  void theTuneSoundsTheSameWhereverThePlayerIs() {
    playback.start(lasting(3.0, FIRST), sounds);
    final SoundInstance tune = played(1).getFirst();
    assertTrue(tune.isRelative());
    assertEquals(SoundInstance.AttenuationType.NONE, tune.getAttenuationType());
  }

  @Test
  void aSecondStingerCutsTheFirstTuneAndStartsFromTheBeginning() {
    final Stinger second = lasting(6.0, SECOND);
    playback.start(lasting(3.0, FIRST), sounds);
    pass(FRAME, false);
    playback.start(second, sounds);
    final List<SoundInstance> tunes = played(2);
    verify(sounds).stop(tunes.getFirst());
    verify(sounds, never()).stop(tunes.getLast());
    assertSame(second, playback.motion().orElseThrow().stinger());
    assertEquals(0.0, seconds());
    assertEquals(6000, millisUntilOver());
  }

  @Test
  void aStingerAfterOneThatEndedLeavesTheLastOfItsTunePlaying() {
    playback.start(lasting(3.0, FIRST), sounds);
    millisUntilOver();
    playback.start(lasting(3.0, SECOND), sounds);
    verify(sounds, never()).stop(any(SoundInstance.class));
  }

  @Test
  void aStingerNeedsNoTune() {
    playback.start(Stinger.lasting(3.0), sounds);
    pass(FRAME, false);
    playback.start(Stinger.lasting(1.0), sounds);
    assertEquals(1000, millisUntilOver());
    verifyNoInteractions(sounds);
  }

  @Test
  void aLongStutterSkipsAheadSoThePictureStaysWithTheTune() {
    playback.start(lasting(6.0, FIRST), sounds);
    pass(2500, false);
    assertEquals(2.5, seconds());
    assertEquals(3500, millisUntilOver());
  }

  @Test
  void aPausedGameHoldsItWhereItWas() {
    playback.start(lasting(3.0, FIRST), sounds);
    pass(1000, false);
    pass(60_000, true);
    assertEquals(1.0, seconds());
    assertEquals(2000, millisUntilOver());
  }

  @Test
  void aBossBarThatGoesAwayDoesNotPullItUpUntilTheNextOnePlays() {
    playback.start(lasting(3.0, FIRST), sounds);
    assertEquals(0, playback.keepBelow(0));
    assertEquals(2, playback.keepBelow(2));
    assertEquals(2, playback.keepBelow(0));
    playback.start(lasting(3.0, FIRST), sounds);
    assertEquals(0, playback.keepBelow(0));
  }

  @Test
  void nothingPlaysBeforeTheFirstOrAfterClearing() {
    playback.advance(false);
    assertFalse(playback.isPlaying());
    playback.start(lasting(3.0, FIRST), sounds);
    assertTrue(playback.isPlaying());
    playback.clear();
    assertFalse(playback.isPlaying());
    assertEquals(Optional.empty(), playback.motion());
  }
}
