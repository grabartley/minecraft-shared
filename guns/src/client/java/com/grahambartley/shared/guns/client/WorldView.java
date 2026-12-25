package com.grahambartley.shared.guns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

final class WorldView {

  private static final Matrix4f WORLD_TO_SCREEN = new Matrix4f();
  private static boolean drawsEntities;

  private WorldView() {}

  static void register() {
    WorldRenderEvents.BEFORE_ENTITIES.register(context -> drawsEntities = true);
    WorldRenderEvents.AFTER_ENTITIES.register(context -> drawsEntities = false);
  }

  static void see(final WorldRenderContext context) {
    WORLD_TO_SCREEN.set(context.projectionMatrix()).mul(context.positionMatrix());
  }

  static boolean shows(final HeldGun gun) {
    return gun.mode().isFirstPerson() || drawsEntities;
  }

  static Vector4f onScreen(final Vector3fc inHand) {
    return HeldGun.onScreen(
        inHand,
        new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()));
  }

  static Vector3f inWorld(final Vector4fc onScreen) {
    return HeldGun.inWorld(onScreen, WORLD_TO_SCREEN);
  }
}
