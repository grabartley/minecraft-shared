package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.client.CounterTrack.Held;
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
    track.tick(PISTOL, 5);
    assertEquals(0.0F, track.pop(0.0F));
    track.tick(PISTOL, 4);
    assertEquals(1.0F, track.pop(0.0F));
    for (int tick = 0; tick < CounterTrack.POP_TICKS; tick++) {
      track.tick(PISTOL, 4);
    }
    assertEquals(0.0F, track.pop(0.0F));
  }

  @Test
  @DisplayName("holding another gun with other rounds does not pop")
  void swapDoesNotPop() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5);
    track.tick(RIFLE, 30);
    assertEquals(0.0F, track.pop(0.0F));
    track.tick(PISTOL, 5);
    track.tick(SAME_PISTOL_NEXT_SLOT, 9);
    assertEquals(0.0F, track.pop(0.0F));
  }

  @Test
  @DisplayName("the reload bar stays with its gun and ends when another is held")
  void barFollowsTheGun() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5);
    track.step(PISTOL, 1, 10);
    track.tick(PISTOL, 5);
    assertTrue(track.reloading());
    assertEquals(0.1F, track.reloaded(0.0F), 1.0E-6F);
    track.tick(SAME_PISTOL_NEXT_SLOT, 5);
    assertFalse(track.reloading());
  }

  @Test
  @DisplayName("a step that arrives before the new gun is seen keeps its bar")
  void earlyStep() {
    final CounterTrack track = new CounterTrack();
    track.tick(PISTOL, 5);
    track.step(RIFLE, 1, 10);
    track.tick(RIFLE, 30);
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
