package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.api.GrappleArrival;
import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrappleEvents;
import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.mixin.ServerPlayNetworkHandlerAccessor;
import com.grahambartley.shared.grapple.network.PullEndedPayload;
import com.grahambartley.shared.grapple.network.PullStartedPayload;
import com.grahambartley.shared.grapple.pull.LedgeRoute;
import com.grahambartley.shared.grapple.pull.Ledges;
import com.grahambartley.shared.grapple.pull.PullRoute;
import com.grahambartley.shared.grapple.pull.PullSession;
import com.grahambartley.shared.grapple.pull.PullSession.Step;
import com.grahambartley.shared.grapple.pull.PullSession.Surroundings;
import com.grahambartley.shared.grapple.pull.Puller;
import com.grahambartley.shared.grapple.pull.ShortRoute;
import com.grahambartley.shared.grapple.pull.TargetBlocks;
import com.grahambartley.shared.grapple.server.ActivePulls.ActivePull;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class ServerPulls {

  private static final ActivePulls PULLS = new ActivePulls(ServerPulls::settle);

  private ServerPulls() {}

  public static void register() {
    ServerTickEvents.END_WORLD_TICK.register(ServerPulls::tick);
    ServerLivingEntityEvents.AFTER_DEATH.register(
        (dead, source) -> PULLS.end(dead.getUuid(), GrappleEnding.DIED));
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> PULLS.end(handler.player.getUuid(), GrappleEnding.LOGGED_OUT));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> PULLS.clear());
    EntityTrackingEvents.START_TRACKING.register(
        (seen, watcher) -> {
          if (seen instanceof ServerPlayerEntity player) {
            current(player).ifPresent(pull -> send(watcher, started(player, pull)));
          }
        });
  }

  public static boolean start(final ServerPlayerEntity player, final GrapplePull pull) {
    final ServerWorld world = player.getServerWorld();
    if (!player.isAlive()
        || player.hasVehicle()
        || !Ledges.isWithinRange(player, pull.target(), pull.range())
        || !TargetBlocks.canHold(world, pull.block())) {
      return false;
    }
    final Optional<PullRoute> route = routeOf(player, pull);
    if (route.isEmpty()) {
      return false;
    }
    final PullSession session =
        PullSession.beginning(pull, route.get(), Puller.of(player), player.isSneaking());
    final boolean begun =
        PULLS.begin(
            player.getUuid(),
            new ActivePull(world, world.getBlockState(pull.block()).getBlock(), session));
    if (begun) {
      broadcast(player, started(player, pull));
    }
    return begun;
  }

  public static Optional<GrapplePull> current(final ServerPlayerEntity player) {
    return PULLS.of(player.getUuid()).map(ActivePull::pull);
  }

  public static boolean stop(final ServerPlayerEntity player, final Identifier id) {
    return PULLS.endIf(
        player.getUuid(), active -> active.pull().id().equals(id), GrappleEnding.STOPPED);
  }

  private static Optional<PullRoute> routeOf(
      final ServerPlayerEntity player, final GrapplePull pull) {
    return pull.arrival() == GrappleArrival.SHORT_OF_TARGET
        ? Optional.of(new ShortRoute(pull.target()))
        : Ledges.routeOnto(player, pull.block(), pull.target()).map(PullRoute.class::cast);
  }

  private static void tick(final ServerWorld world) {
    for (final UUID id : PULLS.players()) {
      final ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(id);
      PULLS
          .of(id)
          .filter(active -> active.world() == world && player != null)
          .ifPresent(active -> pull(player, active));
    }
  }

  private static void pull(final ServerPlayerEntity player, final ActivePull active) {
    if (player.hasVehicle()) {
      PULLS.end(player.getUuid(), GrappleEnding.BLOCKED);
      return;
    }
    final PullSession session = active.session();
    final Surroundings around =
        new Surroundings(
            player.getServerWorld() == active.world(),
            active.stillHolds(),
            player.isSneaking(),
            () -> canLand(player, session.route()));
    switch (session.step(Puller.of(player), around)) {
      case Step.Over over -> PULLS.end(player.getUuid(), over.ending());
      case Step.Onward onward -> {
        PULLS.carryOn(player.getUuid(), active.after(onward.session()));
        if (session.pull().sparesFall() || session.route() instanceof LedgeRoute) {
          player.onLanding();
        }
        carry(player, onward.velocity());
      }
    }
  }

  private static boolean canLand(final ServerPlayerEntity player, final PullRoute route) {
    return switch (route) {
      case ShortRoute ignored -> true;
      case LedgeRoute ledge -> Ledges.canStepOnto(player, ledge.standing());
    };
  }

  private static void settle(final UUID id, final ActivePull ended, final GrappleEnding ending) {
    final ServerPlayerEntity player = ended.world().getServer().getPlayerManager().getPlayer(id);
    if (player == null) {
      return;
    }
    if (ending == GrappleEnding.ARRIVED && ended.session().route() instanceof LedgeRoute ledge) {
      standAt(player, ledge.standing());
    }
    if (ended.pull().sparesFall() && player.isAlive()) {
      FallGuard.spare(player);
    }
    broadcast(player, new PullEndedPayload(player.getId()));
    GrappleEvents.ENDED.invoker().onEnded(player, ended.pull(), ending);
  }

  private static PullStartedPayload started(
      final ServerPlayerEntity player, final GrapplePull pull) {
    return new PullStartedPayload(player.getId(), pull.id(), pull.target());
  }

  private static void broadcast(final ServerPlayerEntity player, final CustomPayload payload) {
    send(player, payload);
    PlayerLookup.tracking(player).forEach(watcher -> send(watcher, payload));
  }

  private static void send(final ServerPlayerEntity to, final CustomPayload payload) {
    if (ServerPlayNetworking.canSend(to, payload.getId())) {
      ServerPlayNetworking.send(to, payload);
    }
  }

  private static void carry(final ServerPlayerEntity player, final Vec3d velocity) {
    player.setVelocity(velocity);
    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player.getId(), velocity));
    ((ServerPlayNetworkHandlerAccessor) player.networkHandler).gbGrapple$setFloatingTicks(0);
  }

  private static void standAt(final ServerPlayerEntity player, final Vec3d standing) {
    carry(player, Vec3d.ZERO);
    player.onLanding();
    player.networkHandler.requestTeleport(
        standing.getX(),
        standing.getY(),
        standing.getZ(),
        player.getYaw(),
        player.getPitch(),
        PositionFlag.ROT);
  }
}
