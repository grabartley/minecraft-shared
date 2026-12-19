package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
}
