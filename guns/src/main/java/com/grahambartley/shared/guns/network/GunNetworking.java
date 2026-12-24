package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.Bashes;
import com.grahambartley.shared.guns.control.Inspections;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.control.Triggers;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.reload.Reloading;
import com.grahambartley.shared.guns.rule.RecoilKick;
import com.grahambartley.shared.guns.rule.Segment;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class GunNetworking {

  static final double TRACER_SEEN_FROM = 128.0;

  private GunNetworking() {}

  public static void register() {
    PayloadTypeRegistry.playS2C().register(GunDataPayload.ID, GunDataPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(RecoilPayload.ID, RecoilPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(ReloadStepPayload.ID, ReloadStepPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(TracerPayload.ID, TracerPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(FlashPayload.ID, FlashPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(WispPayload.ID, WispPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(OwnSmokePayload.ID, OwnSmokePayload.CODEC);
    PayloadTypeRegistry.playS2C().register(CasingPayload.ID, CasingPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(HitMarkPayload.ID, HitMarkPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(ShakePayload.ID, ShakePayload.CODEC);
    PayloadTypeRegistry.playC2S().register(ReloadPayload.ID, ReloadPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(AimPayload.ID, AimPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(SteadyPayload.ID, SteadyPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(TriggerPayload.ID, TriggerPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(InteractPayload.ID, InteractPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(GunActionPayload.ID, GunActionPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        ReloadPayload.ID, (payload, context) -> reloadKey(context.player()));
    ServerPlayNetworking.registerGlobalReceiver(
        AimPayload.ID, (payload, context) -> Aims.want(context.player(), payload.aiming()));
    ServerPlayNetworking.registerGlobalReceiver(
        SteadyPayload.ID, (payload, context) -> Aims.steady(context.player(), payload.steadying()));
    ServerPlayNetworking.registerGlobalReceiver(TriggerPayload.ID, GunNetworking::trigger);
    ServerPlayNetworking.registerGlobalReceiver(
        InteractPayload.ID, (payload, context) -> Interactions.interact(context.player(), payload));
    ServerPlayNetworking.registerGlobalReceiver(
        GunActionPayload.ID, (payload, context) -> act(context.player(), payload.action()));
  }

  public static void send(final ServerPlayerEntity player, final CustomPayload payload) {
    if (ServerPlayNetworking.canSend(player, payload.getId())) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  public static void sendNear(
      final ServerWorld world, final Vec3d at, final double range, final CustomPayload payload) {
    for (final ServerPlayerEntity player : world.getPlayers()) {
      if (player.getEyePos().isInRange(at, range)) {
        send(player, payload);
      }
    }
  }

  public static void sync(final ServerPlayerEntity player) {
    send(player, new GunDataPayload(GunDefinitions.server()));
  }

  public static void syncAll(final MinecraftServer server) {
    server.getPlayerManager().getPlayerList().forEach(GunNetworking::sync);
  }

  public static void recoil(
      final ServerPlayerEntity player,
      final RecoilKick kick,
      final int settleTicks,
      final double bloom) {
    send(player, new RecoilPayload(kick, settleTicks, bloom));
  }

  public static void tracer(
      final ServerWorld world,
      final Function<ServerPlayerEntity, Vec3d> seenFrom,
      final List<Vec3d> ends,
      final GunEffects.Tracer tracer) {
    for (final ServerPlayerEntity player : world.getPlayers()) {
      final Vec3d from = seenFrom.apply(player);
      if (ends.stream()
          .anyMatch(
              end ->
                  Segment.nearest(player.getEyePos(), from, end)
                      .isInRange(player.getEyePos(), TRACER_SEEN_FROM))) {
        send(player, new TracerPayload(from, ends, tracer.ticks(), tracer.color()));
      }
    }
  }

  public static void reloadStep(final LivingEntity holder, final ReloadStepPayload payload) {
    if (holder instanceof ServerPlayerEntity player) {
      send(player, payload);
    }
  }

  private static void trigger(
      final TriggerPayload payload, final ServerPlayNetworking.Context context) {
    if (payload.pulled()) {
      Triggers.pull(context.player());
    } else {
      Triggers.release(context.player());
    }
  }

  static void act(final ServerPlayerEntity player, final GunActionPayload.Action action) {
    switch (action) {
      case INSPECT -> Inspections.inspect(player);
      case BASH -> Bashes.bash(player);
    }
  }

  static void reloadKey(final ServerPlayerEntity player) {
    if (Reloading.reloading(player) || KeyedReloads.start(player)) {
      return;
    }
    Arrays.stream(Hand.values())
        .flatMap(hand -> ResolvedGun.of(player, hand, player.getStackInHand(hand)).stream())
        .findFirst()
        .ifPresent(gun -> GunNoise.play(player, gun.spec().sounds().click()));
  }
}
