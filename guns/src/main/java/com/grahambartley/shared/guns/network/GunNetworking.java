package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.control.Triggers;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import java.util.Arrays;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class GunNetworking {

  private GunNetworking() {}

  public static void register() {
    PayloadTypeRegistry.playS2C().register(GunDataPayload.ID, GunDataPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(RecoilPayload.ID, RecoilPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(ReloadPayload.ID, ReloadPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(AimPayload.ID, AimPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(TriggerPayload.ID, TriggerPayload.CODEC);
    PayloadTypeRegistry.playC2S().register(InteractPayload.ID, InteractPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        ReloadPayload.ID, (payload, context) -> reloadKey(context.player()));
    ServerPlayNetworking.registerGlobalReceiver(
        AimPayload.ID, (payload, context) -> Aims.want(context.player(), payload.aiming()));
    ServerPlayNetworking.registerGlobalReceiver(TriggerPayload.ID, GunNetworking::trigger);
    ServerPlayNetworking.registerGlobalReceiver(
        InteractPayload.ID, (payload, context) -> Interactions.interact(context.player(), payload));
  }

  public static void sync(final ServerPlayerEntity player) {
    if (ServerPlayNetworking.canSend(player, GunDataPayload.ID)) {
      ServerPlayNetworking.send(player, new GunDataPayload(GunDefinitions.server()));
    }
  }

  public static void syncAll(final MinecraftServer server) {
    server.getPlayerManager().getPlayerList().forEach(GunNetworking::sync);
  }

  public static void recoil(
      final ServerPlayerEntity player, final float degrees, final int settleTicks) {
    if (ServerPlayNetworking.canSend(player, RecoilPayload.ID)) {
      ServerPlayNetworking.send(player, new RecoilPayload(degrees, settleTicks));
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

  static void reloadKey(final ServerPlayerEntity player) {
    if (KeyedReloads.start(player)) {
      return;
    }
    Arrays.stream(Hand.values())
        .flatMap(hand -> ResolvedGun.of(player, hand, player.getStackInHand(hand)).stream())
        .findFirst()
        .ifPresent(gun -> GunNoise.play(player, gun.spec().sounds().click()));
  }
}
