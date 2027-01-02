package com.grahambartley.shared.hud.client.stinger;

import com.grahambartley.shared.hud.client.api.PlayClock;
import com.grahambartley.shared.hud.client.api.Stinger;
import java.util.Optional;
import java.util.function.LongSupplier;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

final class StingerPlayback {

  private final PlayClock clock;
  private Optional<Stinger> playing = Optional.empty();
  private Optional<SoundInstance> tune = Optional.empty();
  private int bossBars;

  StingerPlayback(final LongSupplier millis) {
    clock = new PlayClock(millis);
  }

  void start(final Stinger stinger, final SoundManager sounds) {
    if (isPlaying()) {
      tune.ifPresent(sounds::stop);
    }
    playing = Optional.of(stinger);
    clock.restart();
    bossBars = 0;
    tune = stinger.tune().map(StingerPlayback::heardByThisPlayer);
    tune.ifPresent(sounds::play);
  }

  void advance(final boolean paused) {
    clock.advance(paused);
    if (playing.isPresent() && clock.seconds() >= playing.get().seconds()) {
      clear();
    }
  }

  int keepBelow(final int showing) {
    bossBars = Math.max(bossBars, showing);
    return bossBars;
  }

  void clear() {
    playing = Optional.empty();
  }

  boolean isPlaying() {
    return playing.isPresent();
  }

  Optional<StingerMotion> motion() {
    return playing.map(stinger -> new StingerMotion(stinger, clock.seconds()));
  }

  private static SoundInstance heardByThisPlayer(final SoundEvent sound) {
    return new PositionedSoundInstance(
        sound.getId(),
        SoundCategory.PLAYERS,
        1.0F,
        1.0F,
        SoundInstance.createRandom(),
        false,
        0,
        SoundInstance.AttenuationType.NONE,
        0.0,
        0.0,
        0.0,
        true);
  }
}
