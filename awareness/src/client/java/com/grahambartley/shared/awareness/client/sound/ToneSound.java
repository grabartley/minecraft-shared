package com.grahambartley.shared.awareness.client.sound;

import com.grahambartley.shared.awareness.sound.AwarenessSounds;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;

final class ToneSound extends MovingSoundInstance {

  ToneSound() {
    super(AwarenessSounds.NOTICE_TONE, SoundCategory.HOSTILE, SoundInstance.createRandom());
    this.volume = AwarenessSoundPlayer.TONE_VOLUME;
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
