package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class SyncSnapshotTest {

  private static final Identifier GUARDS = Identifier.of("heist", "guards");
  private static final Identifier DOGS = Identifier.of("dogs", "barks");
  private static final UUID ALEX = UUID.randomUUID();
  private static final UUID SAM = UUID.randomUUID();
  private static final Watcher GUARD = new Watcher.EntityWatcher(UUID.randomUUID());
  private static final Watcher FAR_GUARD = new Watcher.EntityWatcher(UUID.randomUUID());
  private static final WatcherRef GUARD_REF = new WatcherRef.EntityRef(1);
  private static final BlockPos GUARD_EYES = new BlockPos(3, 65, -2);

  private static final SyncSnapshot.Resolver NEAR_GUARD_ONLY =
      (watcher, player) ->
          watcher.equals(GUARD)
              ? Optional.of(new PlacedWatcher(GUARD_REF, GUARD_EYES))
              : Optional.empty();

  private final PairTable<Watcher> guards = new PairTable<>(FallRule.of(40, 10.0));
  private final PairTable<Watcher> dogs = new PairTable<>(FallRule.of(40, 10.0));

  @Test
  void sendsEachPlayerTheirOwnRoundedValues() {
    guards.add(GUARD, ALEX, 30.7, 0);
    guards.add(GUARD, SAM, 0.2, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 1);
    assertEquals(
        Map.of(
            GUARD_REF, new WireEntry(GUARDS, GUARD_REF, GUARD_EYES, 30, AwarenessState.SUSPICIOUS)),
        snapshot.get(ALEX));
    assertEquals(
        Map.of(
            GUARD_REF, new WireEntry(GUARDS, GUARD_REF, GUARD_EYES, 1, AwarenessState.SUSPICIOUS)),
        snapshot.get(SAM));
  }

  @Test
  void aChannelWithIndicatorsOffSendsNothing() {
    guards.add(GUARD, ALEX, 50.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(new SyncSnapshot.Source(GUARDS, false, guards)), NEAR_GUARD_ONLY, 1);
    assertTrue(snapshot.isEmpty());
  }

  @Test
  void aWatcherTheResolverCannotPlaceIsLeftOut() {
    guards.add(FAR_GUARD, ALEX, 50.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 1);
    assertTrue(snapshot.isEmpty());
  }

  @Test
  void theStateIsReadAtTheGivenTick() {
    guards.add(GUARD, ALEX, 30.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 40);
    assertEquals(AwarenessState.SEARCHING, snapshot.get(ALEX).get(GUARD_REF).state());
  }

  @Test
  void whenTwoChannelsShareAWatcherTheHigherOneIsSent() {
    guards.add(GUARD, ALEX, 30.0, 0);
    dogs.add(GUARD, ALEX, 80.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(
                new SyncSnapshot.Source(GUARDS, true, guards),
                new SyncSnapshot.Source(DOGS, true, dogs)),
            NEAR_GUARD_ONLY,
            1);
    assertEquals(
        new WireEntry(DOGS, GUARD_REF, GUARD_EYES, 80, AwarenessState.SUSPICIOUS),
        snapshot.get(ALEX).get(GUARD_REF));
  }

  @Test
  void theHigherChannelWinsWhicheverIsReadFirst() {
    guards.add(GUARD, ALEX, 90.0, 0);
    dogs.add(GUARD, ALEX, 20.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(
                new SyncSnapshot.Source(GUARDS, true, guards),
                new SyncSnapshot.Source(DOGS, true, dogs)),
            NEAR_GUARD_ONLY,
            1);
    assertEquals(GUARDS, snapshot.get(ALEX).get(GUARD_REF).channel());
  }
}
