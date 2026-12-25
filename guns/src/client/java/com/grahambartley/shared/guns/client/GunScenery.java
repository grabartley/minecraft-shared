package com.grahambartley.shared.guns.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;

final class GunScenery {

  private GunScenery() {}

  static void register() {
    WorldRenderEvents.AFTER_ENTITIES.register(GunScenery::draw);
  }

  private static void draw(final WorldRenderContext context) {
    if (context.consumers() == null || context.matrixStack() == null) {
      return;
    }
    WorldView.see(context);
    final VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getDebugQuads());
    TracerLines.draw(context, buffer, context.tickCounter().getTickDelta(false));
    LaserLines.draw(context, buffer);
    FlyingCasings.draw(context);
    MuzzleFlashes.draw(context);
    MuzzleWisps.draw(context);
  }
}
