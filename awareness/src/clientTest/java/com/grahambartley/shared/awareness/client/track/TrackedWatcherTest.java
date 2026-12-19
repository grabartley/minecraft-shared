package com.grahambartley.shared.awareness.client.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.network.WireEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class TrackedWatcherTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");
  private static final WatcherRef GUARD = new WatcherRef.EntityRef(1);

  private static WireEntry entry(final int value, final AwarenessState state) {
    return new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, value, state);
  }

  @Test
  void startsAtItsSentLengthWithNoEase() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(50, AwarenessState.SUSPICIOUS), 10);
    assertEquals(12.0F, watcher.length(10.0F), 1.0e-4F);
    assertEquals(50, watcher.value());
    assertEquals(GUARD, watcher.ref());
    assertEquals(CHANNEL, watcher.channel());
  }

  @Test
  void keepsTheEyeBlockOfTheLatestEntry() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(50, AwarenessState.SUSPICIOUS), 0);
    final BlockPos moved = new BlockPos(5, 64, -3);
    watcher.accept(new WireEntry(CHANNEL, GUARD, moved, 50, AwarenessState.SUSPICIOUS), 2);
    assertEquals(moved, watcher.sentEyes());
  }

  @Test
  void easesToANewLengthOverFourTicks() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(1, AwarenessState.SUSPICIOUS), 0);
    watcher.accept(entry(100, AwarenessState.ALERTED), 10);
    assertTrue(watcher.length(11.0F) < 18.0F);
    assertEquals(18.0F, watcher.length(14.0F), 1.0e-4F);
  }

  @Test
  void remembersWhenItWasAlerted() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(40, AwarenessState.SUSPICIOUS), 0);
    assertEquals(-1, watcher.alertedAt());
    watcher.accept(entry(100, AwarenessState.ALERTED), 7);
    watcher.accept(entry(100, AwarenessState.ALERTED), 9);
    assertEquals(7, watcher.alertedAt());
  }

  @Test
  void aRemovedWatcherShrinksAndReadsZero() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(100, AwarenessState.ALERTED), 0);
    watcher.remove(20);
    watcher.remove(25);
    assertEquals(20, watcher.removedAt());
    assertEquals(0, watcher.value());
    assertEquals(6.0F, watcher.length(24.0F), 1.0e-4F);
  }

  @Test
  void comingBackStillAlertedWhileFadingKeepsItsPop() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(100, AwarenessState.ALERTED), 0);
    watcher.remove(5);
    watcher.accept(entry(100, AwarenessState.ALERTED), 8);
    assertFalse(watcher.removed());
    assertEquals(0, watcher.alertedAt());
  }

  @Test
  void theYawTurnsTheShortWayAndStartsWhereFirstAimed() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(30, AwarenessState.SUSPICIOUS), 0);
    assertEquals(0.0F, watcher.yaw(0.0F));
    watcher.aimYaw(170.0F, 0.0F);
    assertEquals(170.0F, watcher.yaw(0.0F), 1.0e-4F);
    watcher.aimYaw(-170.0F, 1.0F);
    assertEquals(190.0F, watcher.yaw(5.0F), 1.0e-4F);
  }

  @Test
  void keepsWhereItWasPlaced() {
    final TrackedWatcher watcher = new TrackedWatcher(entry(30, AwarenessState.SUSPICIOUS), 0);
    assertFalse(watcher.placed());
    watcher.place(new Vec3d(1, 2, 3), new Vec3d(1, 1.5, 3), 12.5);
    watcher.markerClear(true);
    assertTrue(watcher.placed());
    assertEquals(new Vec3d(1, 2, 3), watcher.marker());
    assertEquals(new Vec3d(1, 1.5, 3), watcher.eyes());
    assertEquals(12.5, watcher.distance());
    assertTrue(watcher.markerClear());
  }
}
