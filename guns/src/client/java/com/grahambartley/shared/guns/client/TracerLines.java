package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.TracerPayload;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

final class TracerLines {

  static final double WIDTH = 0.02;

  private static List<TracerLine> lines = List.of();
  @Nullable private static ClientWorld world;

  private TracerLines() {}

  static void add(final TracerPayload payload) {
    follow(MinecraftClient.getInstance().world);
    lines =
        Stream.concat(
                lines.stream(),
                payload.ends().stream()
                    .map(
                        end ->
                            new TracerLine(payload.from(), end, payload.ticks(), payload.color())))
            .toList();
  }

  static void tick(final MinecraftClient client) {
    follow(client.world);
    if (!client.isPaused() && !lines.isEmpty()) {
      lines = lines.stream().map(TracerLine::older).filter(line -> !line.over()).toList();
    }
  }

  private static void follow(@Nullable final ClientWorld current) {
    if (world != current) {
      world = current;
      lines = List.of();
    }
  }

  static void draw(
      final WorldRenderContext context, final VertexConsumer buffer, final float tickDelta) {
    final Vec3d camera = context.camera().getPos();
    for (final TracerLine line : lines) {
      LineBrush.line(
          context.matrixStack().peek(),
          buffer,
          line.from().subtract(camera),
          line.to().subtract(camera),
          WIDTH,
          ColorHelper.Argb.withAlpha(
              MathHelper.floor(line.alpha(tickDelta) * 255.0F), line.color()));
    }
  }
}
