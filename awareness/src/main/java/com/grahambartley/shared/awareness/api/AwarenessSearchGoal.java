package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.level.AwarenessLevel;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class AwarenessSearchGoal extends Goal {

  public static final double ARRIVED_SQUARED = 2.25;
  public static final int REPATH_TICKS = 10;

  private final PathAwareEntity mob;
  private final AwarenessChannel channel;
  private final SearchPlan plan;
  private final SearchRoutine routine = new SearchRoutine();
  private UUID quarry;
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
    final Optional<ServerPlayerEntity> found = quarry();
    found.ifPresent(player -> quarry = player.getUuid());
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
    sinceRepath = REPATH_TICKS;
    player()
        .flatMap(player -> channel.lastSighting(watcher(), player))
        .ifPresentOrElse(seen -> routine.walkTo(seen.at()), routine::stop);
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
    if (player.isPresent() && following(player.get())) {
      final ServerPlayerEntity target = player.get();
      routine.walkTo(
          channel.inSight(watcher(), target)
              ? target.getPos()
              : channel
                  .lastSighting(watcher(), target)
                  .map(LastSighting::at)
                  .orElse(target.getPos()));
      walkTo(routine.spot());
      return;
    }
    if (player.isPresent()
        && routine.step() != SearchRoutine.Step.RETURN
        && channel.inSight(watcher(), player.get())) {
      routine.stop();
      return;
    }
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
  }

  private void walkHome() {
    final Vec3d home = Vec3d.ofBottomCenter(plan.home());
    if (near(home)) {
      mob.getNavigation().stop();
      routine.home();
      return;
    }
    walkTo(home);
  }

  private void walkTo(final Vec3d spot) {
    if (sinceRepath >= REPATH_TICKS || idle()) {
      sinceRepath = 0;
      mob.getNavigation().startMovingTo(spot.x, spot.y, spot.z, plan.speed());
    }
  }

  private boolean pathEnded() {
    return sinceRepath > 0 && sinceRepath < REPATH_TICKS && idle();
  }

  private boolean idle() {
    return mob.getNavigation().isIdle();
  }

  private boolean near(final Vec3d spot) {
    final double dx = spot.x - mob.getX();
    final double dz = spot.z - mob.getZ();
    return dx * dx + dz * dz <= ARRIVED_SQUARED && Math.abs(spot.y - mob.getY()) < 2.0;
  }

  private boolean following(final ServerPlayerEntity player) {
    return channel.value(watcher(), player) >= AwarenessLevel.MAX && plan.follows(player);
  }

  private Optional<ServerPlayerEntity> quarry() {
    if (!(mob.getWorld() instanceof ServerWorld world)) {
      return Optional.empty();
    }
    ServerPlayerEntity best = null;
    double bestValue = 0.0;
    for (final UUID id : channel.playersOf(watcher())) {
      final ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(id);
      if (player == null || player.getWorld() != world) {
        continue;
      }
      final double value = channel.value(watcher(), player);
      if ((following(player) || channel.searches(watcher(), player)) && value > bestValue) {
        best = player;
        bestValue = value;
      }
    }
    return Optional.ofNullable(best);
  }

  private Optional<ServerPlayerEntity> player() {
    if (quarry == null || !(mob.getWorld() instanceof ServerWorld world)) {
      return Optional.empty();
    }
    return Optional.ofNullable(world.getServer().getPlayerManager().getPlayer(quarry));
  }

  private Watcher watcher() {
    return Watcher.of(mob);
  }
}
