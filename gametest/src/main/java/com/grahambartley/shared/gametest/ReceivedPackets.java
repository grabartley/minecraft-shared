package com.grahambartley.shared.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ReceivedPackets {

  private ReceivedPackets() {}

  public static List<Object> all(ServerPlayerEntity player) {
    EmbeddedChannel channel = JoinedPlayers.of(player.getGameProfile()).channel();
    channel.flushOutbound();
    return List.copyOf(channel.outboundMessages());
  }

  public static <T> List<T> ofType(ServerPlayerEntity player, Class<T> type) {
    return all(player).stream().filter(type::isInstance).map(type::cast).toList();
  }

  public static <T extends CustomPayload> List<T> payloads(
      ServerPlayerEntity player, Class<T> type) {
    return ofType(player, CustomPayloadS2CPacket.class).stream()
        .map(CustomPayloadS2CPacket::payload)
        .filter(type::isInstance)
        .map(type::cast)
        .toList();
  }

  public static List<Text> chat(ServerPlayerEntity player) {
    return messages(player, false);
  }

  public static List<Text> actionBar(ServerPlayerEntity player) {
    return messages(player, true);
  }

  public static List<String> chatKeys(ServerPlayerEntity player) {
    return TextKeys.of(chat(player));
  }

  public static List<String> actionBarKeys(ServerPlayerEntity player) {
    return TextKeys.of(actionBar(player));
  }

  public static List<String> messageKeys(ServerPlayerEntity player) {
    return TextKeys.of(
        ofType(player, GameMessageS2CPacket.class).stream()
            .map(GameMessageS2CPacket::content)
            .toList());
  }

  public static void forget(ServerPlayerEntity player) {
    EmbeddedChannel channel = JoinedPlayers.of(player.getGameProfile()).channel();
    channel.flushOutbound();
    channel.outboundMessages().clear();
  }

  public static List<Object> take(ServerPlayerEntity player) {
    List<Object> received = all(player);
    forget(player);
    return received;
  }

  private static List<Text> messages(ServerPlayerEntity player, boolean overlay) {
    return ofType(player, GameMessageS2CPacket.class).stream()
        .filter(packet -> packet.overlay() == overlay)
        .map(GameMessageS2CPacket::content)
        .toList();
  }
}
