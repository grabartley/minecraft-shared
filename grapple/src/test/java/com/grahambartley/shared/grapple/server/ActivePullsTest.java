package com.grahambartley.shared.grapple.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.grapple.api.GrappleArrival;
import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.pull.PullProgress;
import com.grahambartley.shared.grapple.pull.PullSession;
import com.grahambartley.shared.grapple.pull.ShortRoute;
import com.grahambartley.shared.grapple.server.ActivePulls.ActivePull;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ActivePullsTest {

  private static final UUID PLAYER = new UUID(0L, 1L);
  private static final UUID OTHER = new UUID(0L, 2L);

  private final List<Ended> ended = new ArrayList<>();
  private final ActivePulls pulls =
      new ActivePulls((player, pull, ending) -> ended.add(new Ended(player, pull, ending)));

  private static ActivePull pull(final String name) {
    final GrapplePull pull =
        new GrapplePull(
            Identifier.of("test", name),
            BlockPos.ORIGIN,
            Vec3d.ZERO,
            GrappleArrival.SHORT_OF_TARGET,
            1.0,
            1.0,
            1.0,
            false);
    return new ActivePull(
        null,
        null,
        new PullSession(
            pull,
            new ShortRoute(Vec3d.ZERO),
            20,
            0,
            PullProgress.startingAt(1.0, 1),
            PullSession.Answer.awaitedFrom(Vec3d.ZERO),
            false));
  }

  @ParameterizedTest
  @EnumSource(GrappleEnding.class)
  @DisplayName("a pull ends once, with the reason it is given")
  void endsOnce(final GrappleEnding ending) {
    pulls.begin(PLAYER, pull("first"));
    assertTrue(pulls.end(PLAYER, ending));
    assertFalse(pulls.end(PLAYER, ending));
    assertEquals(List.of(new Ended(PLAYER, pull("first"), ending)), ended);
    assertEquals(Optional.empty(), pulls.of(PLAYER));
  }

  @Test
  @DisplayName("a second pull for a player replaces the first")
  void replaces() {
    pulls.begin(PLAYER, pull("first"));
    pulls.begin(OTHER, pull("other"));
    pulls.begin(PLAYER, pull("second"));
    assertEquals(List.of(new Ended(PLAYER, pull("first"), GrappleEnding.REPLACED)), ended);
    assertEquals(Optional.of(pull("second")), pulls.of(PLAYER));
    assertEquals(Optional.of(pull("other")), pulls.of(OTHER));
  }

  @Test
  @DisplayName("a pull stopped by whoever heard it replace another has not begun")
  void stoppedWhileReplacing() {
    final List<ActivePulls> own = new ArrayList<>();
    own.add(
        new ActivePulls(
            (player, pull, ending) -> {
              if (ending == GrappleEnding.REPLACED) {
                own.getFirst().end(player, GrappleEnding.STOPPED);
              }
            }));
    assertTrue(own.getFirst().begin(PLAYER, pull("first")));
    assertFalse(own.getFirst().begin(PLAYER, pull("second")));
    assertEquals(Optional.empty(), own.getFirst().of(PLAYER));
  }

  @Test
  @DisplayName("a pull that does not match is left alone")
  void onlyMatching() {
    pulls.begin(PLAYER, pull("first"));
    assertFalse(pulls.endIf(PLAYER, pull -> false, GrappleEnding.STOPPED));
    assertEquals(List.of(), ended);
    assertTrue(pulls.endIf(PLAYER, pull("first")::equals, GrappleEnding.STOPPED));
  }

  @Test
  @DisplayName("a pull that has ended is not brought back by its last tick")
  void notBroughtBack() {
    pulls.carryOn(PLAYER, pull("first"));
    assertEquals(List.of(), pulls.players());
  }

  private record Ended(UUID player, ActivePull pull, GrappleEnding ending) {}
}
