package com.grahambartley.shared.awareness.api;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class AwarenessSearchGoal extends Goal {

  private static final double ARRIVED_SQUARED = 2.25;
  private static final double ARRIVED_HEIGHT = 2.0;
  private static final int REPATH_TICKS = 10;

  private final PathAwareEntity mob;
  private final AwarenessChannel channel;
  private final SearchPlan plan;
  private final SearchRoutine routine = new SearchRoutine();
  private UUID quarry;
  private long searchedTick;
  private int sinceRepath;

  public AwarenessSearchGoal(
      final PathAwareEntity mob, final AwarenessChannel channel, final SearchPlan plan) {
    this.mob = mob;
    this.channel = channel;
    this.plan = plan;
    setControls(EnumSet.of(Control.MOVE, Control.LOOK));
  }

  @Override
  public boolean canStart() {
    final Optional<UUID> found = quarry();
    found.ifPresent(player -> quarry = player);
    return found.isPresent();
  }

  @Override
  public boolean shouldContinue() {
    return routine.step() != SearchRoutine.Step.DONE;
  }

  @Override
  public boolean shouldRunEveryTick() {
    return true;
  }

  @Override
  public void start() {
    player()
        .flatMap(player -> channel.lastSighting(watcher(), player))
        .ifPresentOrElse(this::searchFrom, routine::stop);
  }

  @Override
  public void stop() {
    routine.stop();
    quarry = null;
    mob.getNavigation().stop();
  }

  @Override
  public void tick() {
    sinceRepath++;
    final Optional<ServerPlayerEntity> player = player();
    if (player.isEmpty()) {
      routine.stop();
      return;
    }
    final ServerPlayerEntity target = player.get();
    final Optional<LastSighting> seen = channel.lastSighting(watcher(), target);
    switch (SearchDecision.next(facts(target, seen))) {
      case FOLLOW -> follow(target, seen.orElseThrow());
      case STOP -> routine.stop();
      case SEARCH_AGAIN -> {
        searchFrom(seen.orElseThrow());
        walkTo(routine.spot());
      }
      case CARRY_ON -> carryOn();
    }
  }

  private SearchDecision.Facts facts(
      final ServerPlayerEntity target, final Optional<LastSighting> seen) {
    return new SearchDecision.Facts(
        following(target),
        channel.inSight(watcher(), target),
        channel.searches(watcher(), target),
        seen.map(LastSighting::tick).orElse(Long.MIN_VALUE),
        searchedTick);
  }

  private void follow(final ServerPlayerEntity target, final LastSighting seen) {
    final Vec3d spot = channel.inSight(watcher(), target) ? target.getPos() : seen.at();
    if (routine.step() != SearchRoutine.Step.WALK) {
      repathNow();
    }
    searchedTick = seen.tick();
    routine.walkTo(spot);
    walkTo(spot);
  }

  private void searchFrom(final LastSighting seen) {
    searchedTick = seen.tick();
    routine.walkTo(seen.at());
    repathNow();
  }

  private void carryOn() {
    switch (routine.step()) {
      case WALK -> walkThenLook();
      case LOOK -> look();
      case RETURN -> walkHome();
      case DONE -> {}
    }
  }

  private void walkThenLook() {
    if (near(routine.spot()) || pathEnded()) {
      mob.getNavigation().stop();
      routine.arrived(mob.getHeadYaw());
      return;
    }
    walkTo(routine.spot());
  }

  private void look() {
    mob.getNavigation().stop();
    final Vec3d ahead = Gaze.of(mob).ahead(routine.lookYaw());
    mob.getLookControl().lookAt(ahead.x, ahead.y, ahead.z);
    routine.tickLook();
    if (routine.step() == SearchRoutine.Step.RETURN) {
      repathNow();
    }
  }

  private void walkHome() {
    final Vec3d home = Vec3d.ofBottomCenter(plan.home());
    if (near(home) || pathEnded()) {
      mob.getNavigation().stop();
      routine.home();
      return;
    }
    walkTo(home);
  }

  private void repathNow() {
    sinceRepath = REPATH_TICKS;
  }

  private void walkTo(final Vec3d spot) {
    if (sinceRepath >= REPATH_TICKS) {
      sinceRepath = 0;
      mob.getNavigation().startMovingTo(spot.x, spot.y, spot.z, plan.speed());
    }
  }

  private boolean pathEnded() {
    return sinceRepath > 0 && sinceRepath < REPATH_TICKS && mob.getNavigation().isIdle();
  }

  private boolean near(final Vec3d spot) {
    final double dx = spot.x - mob.getX();
    final double dz = spot.z - mob.getZ();
    return dx * dx + dz * dz <= ARRIVED_SQUARED && Math.abs(spot.y - mob.getY()) < ARRIVED_HEIGHT;
  }

  private boolean following(final ServerPlayerEntity player) {
    return channel.value(watcher(), player) >= AwarenessChannel.MAX
        && plan.follows(player)
        && channel.lastSighting(watcher(), player).isPresent();
  }

  private Optional<UUID> quarry() {
    if (!(mob.getWorld() instanceof ServerWorld world)) {
      return Optional.empty();
    }
    final List<SearchDecision.Candidate> candidates = new ArrayList<>();
    for (final UUID id : channel.playersOf(watcher())) {
      final ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(id);
      if (player != null && player.getWorld() == world) {
        candidates.add(
            new SearchDecision.Candidate(
                id,
                channel.value(watcher(), player),
                following(player),
                channel.searches(watcher(), player)));
      }
    }
    return SearchDecision.quarry(candidates);
  }

  private Optional<ServerPlayerEntity> player() {
    if (quarry == null || !(mob.getWorld() instanceof ServerWorld world)) {
      return Optional.empty();
    }
    final ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(quarry);
    return player != null && player.getWorld() == world ? Optional.of(player) : Optional.empty();
  }

  private Watcher watcher() {
    return Watcher.of(mob);
  }
}
