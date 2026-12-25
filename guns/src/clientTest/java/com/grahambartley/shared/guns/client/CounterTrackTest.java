package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.client.CounterTrack.Held;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class CounterTrackTest {

  private static final Held PISTOL = new Held(Items.BOW, 0);
  private static final Held SAME_PISTOL_NEXT_SLOT = new Held(Items.BOW, 1);
  private static final Held RIFLE = new Held(Items.CROSSBOW, 0);

  @Test
  @DisplayName("the number pops when the rounds change, then settles")
  void pops() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5, 0);
    assertEquals(0.0F, track.pop(0.0F));
    track.tick(PISTOL, 4, 0);
    assertEquals(1.0F, track.pop(0.0F));
    for (int tick = 0; tick < CounterTrack.POP_TICKS; tick++) {
      track.tick(PISTOL, 4, 0);
    }
    assertEquals(0.0F, track.pop(0.0F));
  }

  @Test
  @DisplayName("a counter left alone fades back until its rounds change or a reload starts")
  void fadesBack() {
    final CounterTrack track = new CounterTrack();
    rest(track, 5);
    assertEquals(CounterTrack.RESTING, track.attention(0.0F));
    track.tick(PISTOL, 4, 0);
    assertEquals(1.0F, track.attention(0.0F));
    rest(track, 4);
    track.tick(PISTOL, 4, 20);
    assertEquals(1.0F, track.attention(0.0F));
    rest(track, 4);
    track.step(PISTOL, 1, 10);
    track.tick(PISTOL, 4, 0);
    assertEquals(1.0F, track.attention(0.0F));
  }

  @Test
  @DisplayName("taking out a gun brings its counter forward")
  void newGunIsSeen() {
    final CounterTrack track = new CounterTrack();
    rest(track, 5);
    track.tick(RIFLE, 5, 0);
    assertEquals(1.0F, track.attention(0.0F));
  }

  @Test
  @DisplayName("the rounds just fired are known only while the number pops")
  void before() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5, 0);
    track.tick(PISTOL, 3, 0);
    assertEquals(5, track.before());
    rest(track, 3);
    assertEquals(3, track.before());
  }

  private static void rest(final CounterTrack track, final int loaded) {
    for (int tick = 0; tick <= CounterTrack.QUIET_TICKS + CounterTrack.FADE_TICKS; tick++) {
      track.tick(PISTOL, loaded, 0);
    }
  }

  @Test
  @DisplayName("holding another gun with other rounds does not pop")
  void swapDoesNotPop() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5, 0);
    track.tick(RIFLE, 30, 0);
    assertEquals(0.0F, track.pop(0.0F));
    track.tick(PISTOL, 5, 0);
    track.tick(SAME_PISTOL_NEXT_SLOT, 9, 0);
    assertEquals(0.0F, track.pop(0.0F));
  }

  @Test
  @DisplayName("the reload bar stays with its gun and ends when another is held")
  void barFollowsTheGun() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5, 0);
    track.step(PISTOL, 1, 10);
    track.tick(PISTOL, 5, 0);
    assertTrue(track.reloading());
    assertEquals(0.1F, track.reloaded(0.0F), 1.0E-6F);
    track.tick(SAME_PISTOL_NEXT_SLOT, 5, 0);
    assertFalse(track.reloading());
  }

  @Test
  @DisplayName("a step that arrives before the new gun is seen keeps its bar")
  void earlyStep() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5, 0);
    track.step(RIFLE, 1, 10);
    track.tick(RIFLE, 30, 0);
    assertTrue(track.reloading());
    assertEquals(0.0F, track.pop(0.0F));
  }

  @Test
  @DisplayName("an ended reload and an empty hand both drop the bar")
  void ends() {
    final CounterTrack track = new CounterTrack();
    track.step(PISTOL, 1, 10);
    track.endReload();
    assertFalse(track.reloading());
    track.step(PISTOL, 1, 10);
    track.reset();
    assertFalse(track.reloading());
  }
}
