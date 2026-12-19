package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.Crossing;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class SyncPlanTest {

  private static final Identifier CHANNEL = Identifier.of("heist", "guards");
  private static final WatcherRef GUARD = new WatcherRef.EntityRef(1);
  private static final WatcherRef EYE = new WatcherRef.BlockRef(new BlockPos(4, 70, 4));

  private static WireEntry entry(final WatcherRef ref, final int value) {
    return new WireEntry(CHANNEL, ref, BlockPos.ORIGIN, value, AwarenessState.SUSPICIOUS);
  }

  @Test
  void nothingChangedSendsNothing() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30));
    assertTrue(SyncPlan.between(sent, Map.of(GUARD, entry(GUARD, 30))).empty());
  }

  @Test
  void sendsOnlyTheEntriesThatChanged() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30), EYE, entry(EYE, 10));
    final SyncPlan plan =
        SyncPlan.between(sent, Map.of(GUARD, entry(GUARD, 31), EYE, entry(EYE, 10)));
    assertEquals(List.of(entry(GUARD, 31)), plan.updates());
    assertEquals(List.of(), plan.removals());
  }

  @Test
  void aStateChangeAtTheSameValueIsSent() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30));
    final WireEntry searching =
        new WireEntry(CHANNEL, GUARD, BlockPos.ORIGIN, 30, AwarenessState.SEARCHING);
    assertEquals(List.of(searching), SyncPlan.between(sent, Map.of(GUARD, searching)).updates());
  }

  @Test
  void aWatcherThatMovesToAnotherBlockIsSentAgain() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30));
    final WireEntry moved =
        new WireEntry(CHANNEL, GUARD, new BlockPos(1, 0, 0), 30, AwarenessState.SUSPICIOUS);
    assertEquals(List.of(moved), SyncPlan.between(sent, Map.of(GUARD, moved)).updates());
  }

  @Test
  void aWatcherThatIsGoneIsRemoved() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30), EYE, entry(EYE, 10));
    final SyncPlan plan = SyncPlan.between(sent, Map.of(EYE, entry(EYE, 10)));
    assertEquals(List.of(GUARD), plan.removals());
    assertEquals(List.of(), plan.updates());
  }

  @Test
  void removeAllRemovesEverySentWatcher() {
    final Map<WatcherRef, WireEntry> sent = Map.of(GUARD, entry(GUARD, 30), EYE, entry(EYE, 10));
    final SyncPlan plan = SyncPlan.removeAll(sent);
    assertEquals(Set.of(GUARD, EYE), Set.copyOf(plan.removals()));
    assertEquals(List.of(), plan.updates());
  }

  @Test
  void thenKeepsBothPlansInOrder() {
    final SyncPlan first = new SyncPlan(List.of(EYE), List.of(entry(GUARD, 1)));
    final SyncPlan second = new SyncPlan(List.of(GUARD), List.of(entry(EYE, 2)));
    final SyncPlan joined = first.then(second);
    assertEquals(List.of(entry(GUARD, 1), entry(EYE, 2)), joined.updates());
    assertEquals(List.of(EYE, GUARD), joined.removals());
    assertFalse(joined.empty());
  }

  @Test
  void anEntryWithCrossingsIsSentEvenWhenNothingElseChanged() {
    final WireEntry noticed =
        new WireEntry(
            CHANNEL,
            GUARD,
            BlockPos.ORIGIN,
            30,
            AwarenessState.SUSPICIOUS,
            Set.of(Crossing.NOTICED));
    final SyncPlan plan = SyncPlan.between(Map.of(GUARD, entry(GUARD, 30)), Map.of(GUARD, noticed));
    assertEquals(List.of(noticed), plan.updates());
  }

  @Test
  void anEntryIsNotSentAgainJustBecauseTheLastOneHadCrossings() {
    final WireEntry noticed =
        new WireEntry(
            CHANNEL,
            GUARD,
            BlockPos.ORIGIN,
            30,
            AwarenessState.SUSPICIOUS,
            Set.of(Crossing.NOTICED));
    assertTrue(SyncPlan.between(Map.of(GUARD, noticed), Map.of(GUARD, entry(GUARD, 30))).empty());
  }

  @Test
  void withoutAResetOnlyChangesAreSent() {
    final SyncPlan plan =
        SyncPlan.of(
            Map.of(GUARD, entry(GUARD, 10)),
            Map.of(GUARD, entry(GUARD, 10), EYE, entry(EYE, 5)),
            false);
    assertEquals(List.of(entry(EYE, 5)), plan.updates());
    assertEquals(List.of(), plan.removals());
  }

  @Test
  void aResetRemovesEverythingSentThenSendsTheWholeView() {
    final SyncPlan plan =
        SyncPlan.of(Map.of(GUARD, entry(GUARD, 10)), Map.of(GUARD, entry(GUARD, 10)), true);
    assertEquals(List.of(GUARD), plan.removals());
    assertEquals(List.of(entry(GUARD, 10)), plan.updates());
  }

  @Test
  void aSmallPlanIsSentWhole() {
    final SyncPlan plan = new SyncPlan(List.of(EYE), List.of(entry(GUARD, 1)));
    assertEquals(List.of(plan), plan.split(4));
  }

  @Test
  void aLargePlanIsSplitWithRemovalsFirstAndNothingLost() {
    final List<WatcherRef> removals =
        IntStream.range(0, 5).mapToObj(id -> (WatcherRef) new WatcherRef.EntityRef(id)).toList();
    final List<WireEntry> updates =
        IntStream.range(100, 107).mapToObj(id -> entry(new WatcherRef.EntityRef(id), 9)).toList();
    final List<SyncPlan> parts = new SyncPlan(removals, updates).split(2);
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
