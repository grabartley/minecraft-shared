package com.grahambartley.shared.awareness.client.sound;

import com.grahambartley.shared.awareness.client.track.Cue;
import com.grahambartley.shared.awareness.sound.AwarenessSounds;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

public final class AwarenessSoundPlayer {

  public static final float TICK_VOLUME = 0.6F;
  public static final float STING_VOLUME = 1.0F;
  private static final float TONE_VOLUME = 0.4F;

  private final ToneSwitch toneSwitch = new ToneSwitch();
  private ToneSound tone;

  public void play(final List<Cue> cues) {
    for (final Cue cue : cues) {
      switch (cue) {
        case TICK -> play(AwarenessSounds.NOTICE_TICK, TICK_VOLUME);
        case STING -> play(AwarenessSounds.NOTICE_STING, STING_VOLUME);
      }
    }
  }

  public void tone(final boolean wanted, final long now) {
    final SoundManager sounds = MinecraftClient.getInstance().getSoundManager();
    switch (toneSwitch.next(wanted, tone != null && sounds.isPlaying(tone), now)) {
      case START -> {
        stopSound();
        tone = new ToneSound();
        sounds.play(tone);
      }
      case STOP -> stopSound();
      case NOTHING -> {}
    }
  }

  public void stopTone() {
    toneSwitch.reset();
    stopSound();
  }

  private void stopSound() {
    if (tone != null) {
      tone.stop();
      tone = null;
    }
  }

  private static void play(final SoundEvent sound, final float volume) {
    MinecraftClient.getInstance()
        .getSoundManager()
        .play(
            new PositionedSoundInstance(
                sound.getId(),
                SoundCategory.HOSTILE,
                volume,
                1.0F,
                SoundInstance.createRandom(),
                false,
                0,
                SoundInstance.AttenuationType.NONE,
                0.0,
                0.0,
                0.0,
                true));
  }

  private static final class ToneSound extends MovingSoundInstance {

    ToneSound() {
      super(AwarenessSounds.NOTICE_TONE, SoundCategory.HOSTILE, SoundInstance.createRandom());
      this.volume = TONE_VOLUME;
      this.pitch = 1.0F;
      this.repeat = true;
      this.repeatDelay = 0;
      this.relative = true;
      this.attenuationType = SoundInstance.AttenuationType.NONE;
    }

    void stop() {
      setDone();
    }

    @Override
    public void tick() {}
  }
}
