package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AwarenessSyncTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");
  private static final WatcherRef GUARD = new WatcherRef.EntityRef(1);
  private static final WatcherRef EYE = new WatcherRef.EntityRef(2);

  private static WireEntry entry(final WatcherRef ref, final int value) {
    return new WireEntry(CHANNEL, ref, BlockPos.ORIGIN, value, AwarenessState.SUSPICIOUS);
  }

  @ParameterizedTest
  @CsvSource({"0, true", "1, false", "2, true", "3, false", "1000, true"})
  void sendsAtMostOnceEveryTwoTicks(final long tick, final boolean due) {
    assertEquals(due, AwarenessSync.due(tick));
  }

  @Test
  void withoutAResetOnlyChangesAreSent() {
    final SyncPlan plan =
        AwarenessSync.plan(
            Map.of(GUARD, entry(GUARD, 10)),
            Map.of(GUARD, entry(GUARD, 10), EYE, entry(EYE, 5)),
            false);
    assertEquals(List.of(entry(EYE, 5)), plan.updates());
    assertEquals(List.of(), plan.removals());
  }

  @Test
  void aResetRemovesEverythingSentThenSendsTheWholeView() {
    final SyncPlan plan =
        AwarenessSync.plan(Map.of(GUARD, entry(GUARD, 10)), Map.of(GUARD, entry(GUARD, 10)), true);
    assertEquals(List.of(GUARD), plan.removals());
    assertEquals(List.of(entry(GUARD, 10)), plan.updates());
  }

  @Test
  void aSmallPlanIsSentWhole() {
    final SyncPlan plan = new SyncPlan(List.of(EYE), List.of(entry(GUARD, 1)));
    assertEquals(List.of(plan), AwarenessSync.split(plan, 4));
  }

  @Test
  void aLargePlanIsSplitWithRemovalsFirstAndNothingLost() {
    final List<WatcherRef> removals =
        IntStream.range(0, 5).mapToObj(id -> (WatcherRef) new WatcherRef.EntityRef(id)).toList();
    final List<WireEntry> updates =
        IntStream.range(100, 107).mapToObj(id -> entry(new WatcherRef.EntityRef(id), 9)).toList();
    final List<SyncPlan> parts = AwarenessSync.split(new SyncPlan(removals, updates), 2);
    final List<WatcherRef> allRemovals = new ArrayList<>();
    final List<WireEntry> allUpdates = new ArrayList<>();
    boolean updatesStarted = false;
    for (final SyncPlan part : parts) {
      assertTrue(part.removals().size() <= 2 && part.updates().size() <= 2);
      assertFalse(updatesStarted && !part.removals().isEmpty());
      updatesStarted |= !part.updates().isEmpty();
      allRemovals.addAll(part.removals());
      allUpdates.addAll(part.updates());
    }
    assertEquals(removals, allRemovals);
    assertEquals(updates, allUpdates);
    assertEquals(7, parts.size());
  }
}
