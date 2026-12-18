package com.grahambartley.shared.guns.network;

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
    ServerPlayNetworking.registerGlobalReceiver(
        ReloadPayload.ID, (payload, context) -> reloadKey(context.player()));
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
