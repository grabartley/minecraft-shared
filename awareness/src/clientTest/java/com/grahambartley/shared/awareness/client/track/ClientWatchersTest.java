package com.grahambartley.shared.awareness.client.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.network.WireEntry;
import java.util.List;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClientWatchersTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");
  private static final WatcherRef GUARD = new WatcherRef.EntityRef(1);
  private static final WatcherRef EYE = new WatcherRef.EntityRef(2);

  private final ClientWatchers watchers = new ClientWatchers();

  private static AwarenessPayload update(
      final WatcherRef ref, final int value, final AwarenessState state) {
    return new AwarenessPayload(
        List.of(), List.of(new WireEntry(CHANNEL, ref, BlockPos.ORIGIN, value, state)));
  }

  private static AwarenessPayload removal(final WatcherRef ref) {
    return new AwarenessPayload(List.of(ref), List.of());
  }

  private void tick(final int ticks) {
    for (int i = 0; i < ticks; i++) {
      watchers.tick();
    }
  }

  @Test
  void aNewWatcherTicks() {
    assertEquals(List.of(Cue.TICK), watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS)));
    assertEquals(1, watchers.all().size());
  }

  @Test
  void risingDoesNotTickAgain() {
    watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS));
    assertEquals(List.of(), watchers.accept(update(GUARD, 40, AwarenessState.SUSPICIOUS)));
  }

  @Test
  void reachingAlertedStingsOnce() {
    watchers.accept(update(GUARD, 80, AwarenessState.SUSPICIOUS));
    assertEquals(List.of(Cue.STING), watchers.accept(update(GUARD, 100, AwarenessState.ALERTED)));
    assertEquals(List.of(), watchers.accept(update(GUARD, 100, AwarenessState.ALERTED)));
  }

  @Test
  void aWatcherFirstSeenAlertedTicksAndStings() {
    assertEquals(
        List.of(Cue.TICK, Cue.STING), watchers.accept(update(GUARD, 100, AwarenessState.ALERTED)));
  }

  @Test
  void alertedAgainAfterFallingStingsAgain() {
    watchers.accept(update(GUARD, 100, AwarenessState.ALERTED));
    watchers.accept(update(GUARD, 90, AwarenessState.SEARCHING));
    assertEquals(List.of(Cue.STING), watchers.accept(update(GUARD, 100, AwarenessState.ALERTED)));
  }

  @Test
  void aWatcherBackWithinThreeSecondsDoesNotTick() {
    watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS));
    watchers.accept(removal(GUARD));
    tick(59);
    assertEquals(List.of(), watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS)));
  }

  @Test
  void aWatcherBackAfterThreeSecondsTicksAgain() {
    watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS));
    watchers.accept(removal(GUARD));
    tick(60);
    assertEquals(List.of(Cue.TICK), watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS)));
  }

  @Test
  void eachWatcherHasItsOwnTickCooldown() {
    watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS));
    assertEquals(List.of(Cue.TICK), watchers.accept(update(EYE, 5, AwarenessState.SUSPICIOUS)));
  }

  @Test
  void aRemovedWatcherFadesThenIsDropped() {
    watchers.accept(update(GUARD, 30, AwarenessState.SUSPICIOUS));
    watchers.accept(removal(GUARD));
    final TrackedWatcher guard = watchers.all().iterator().next();
    assertTrue(guard.removed());
    assertEquals(0, guard.value());
    tick(19);
    assertEquals(1, watchers.all().size());
    tick(1);
    assertTrue(watchers.all().isEmpty());
  }

  @Test
  void aWatcherSentAgainWhileFadingComesBack() {
    watchers.accept(update(GUARD, 30, AwarenessState.SUSPICIOUS));
    watchers.accept(removal(GUARD));
    tick(10);
    watchers.accept(update(GUARD, 30, AwarenessState.SUSPICIOUS));
    tick(30);
    assertFalse(watchers.all().iterator().next().removed());
  }

  @Test
  void anAlertedWatcherBackWhileFadingDoesNotStingAgain() {
    watchers.accept(update(GUARD, 100, AwarenessState.ALERTED));
    watchers.accept(removal(GUARD));
    tick(10);
    assertEquals(List.of(), watchers.accept(update(GUARD, 100, AwarenessState.ALERTED)));
  }

  @Test
  void removalsInAPayloadComeBeforeItsUpdates() {
    watchers.accept(update(GUARD, 30, AwarenessState.SUSPICIOUS));
    watchers.accept(
        new AwarenessPayload(
            List.of(GUARD),
            List.of(
                new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 40, AwarenessState.SUSPICIOUS))));
    assertFalse(watchers.all().iterator().next().removed());
  }

  @Test
  void removingAnUnknownWatcherDoesNothing() {
    watchers.accept(removal(GUARD));
    assertTrue(watchers.all().isEmpty());
  }

  @ParameterizedTest
  @CsvSource({
    "49, SUSPICIOUS, false",
    "50, SUSPICIOUS, true",
    "99, SEARCHING, true",
    "100, ALERTED, false"
  })
  void theToneSoundsFromFiftyToNinetyNine(
      final int value, final AwarenessState state, final boolean on) {
    watchers.accept(update(GUARD, value, state));
    assertEquals(on, watchers.toneOn());
  }

  @Test
  void theToneStopsWhenTheWatcherIsRemoved() {
    watchers.accept(update(GUARD, 60, AwarenessState.SUSPICIOUS));
    watchers.accept(removal(GUARD));
    assertFalse(watchers.toneOn());
  }

  @Test
  void clearForgetsEverythingIncludingCooldowns() {
    watchers.accept(update(GUARD, 30, AwarenessState.SUSPICIOUS));
    watchers.clear();
    assertTrue(watchers.all().isEmpty());
    assertEquals(List.of(Cue.TICK), watchers.accept(update(GUARD, 5, AwarenessState.SUSPICIOUS)));
  }

  @Test
  void countsTicks() {
    tick(3);
    assertEquals(3, watchers.now());
  }
}
