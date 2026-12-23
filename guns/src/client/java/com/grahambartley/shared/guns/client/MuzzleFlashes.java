package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.FlashPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MuzzleFlashes {

  static final float PIXELS = 16.0F;

  private record Holding(int holder, boolean mainHand) {}

  private static final List<Flash> FLASHES = new ArrayList<>();
  @Nullable private static Holding holding;

  private MuzzleFlashes() {}

  static void add(final MinecraftClient client, final FlashPayload payload) {
    if (client.world != null) {
      FLASHES.removeIf(
          flash ->
              flash.payload().holder() == payload.holder()
                  && flash.payload().mainHand() == payload.mainHand());
      FLASHES.add(new Flash(payload, client.world.random.nextFloat() * MathHelper.TAU));
    }
  }

  static void tick(final MinecraftClient client) {
    if (!client.isPaused()) {
      FLASHES.forEach(Flash::tick);
      FLASHES.removeIf(Flash::over);
    }
  }

  static void reset() {
    FLASHES.clear();
  }

  public static void holding(
      final LivingEntity holder,
      final boolean leftHanded,
      final ModelTransformationMode mode,
      final Runnable draw) {
    if (FLASHES.isEmpty() || !inHand(mode)) {
      draw.run();
      return;
    }
    holding =
        new Holding(
            holder.getId(), Muzzle.rightArm(holder.getMainArm(), Hand.MAIN_HAND) != leftHanded);
    try {
      draw.run();
    } finally {
      holding = null;
    }
  }

  private static boolean inHand(final ModelTransformationMode mode) {
    return mode.isFirstPerson()
        || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
        || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
  }

  public static void atBarrel(final MatrixStack matrices, final VertexConsumerProvider consumers) {
    if (holding == null) {
      return;
    }
    for (final Flash flash : FLASHES) {
      final FlashPayload payload = flash.payload();
      if (payload.holder() == holding.holder()
          && payload.mainHand() == holding.mainHand()
          && payload.barrel().isPresent()) {
        final Vec3d barrel = payload.barrel().get();
        final Vector3f at =
            matrices
                .peek()
                .getPositionMatrix()
                .transformPosition(
                    (float) barrel.x / PIXELS,
                    (float) barrel.y / PIXELS,
                    (float) barrel.z / PIXELS,
                    new Vector3f());
        draw(new MatrixStack().peek(), consumers, flash, at);
        flash.drawnInHand();
      }
    }
  }

  static void draw(final WorldRenderContext context) {
    for (final Flash flash : FLASHES) {
      final FlashPayload payload = flash.payload();
      final Entity entity = context.world().getEntityById(payload.holder());
      if (!(entity instanceof LivingEntity holder)
          || !flash.floats(
              holder == context.camera().getFocusedEntity() && !context.camera().isThirdPerson())) {
        continue;
      }
      final float tickDelta = tickDelta();
      final Vec3d at =
          holder
              .getCameraPosVec(tickDelta)
              .add(
                  Muzzle.offset(
                      holder.getRotationVec(tickDelta),
                      holder.getYaw(tickDelta),
                      Muzzle.rightArm(
                          holder.getMainArm(),
                          payload.mainHand() ? Hand.MAIN_HAND : Hand.OFF_HAND)))
              .subtract(context.camera().getPos());
      draw(context.matrixStack().peek(), context.consumers(), flash, at.toVector3f());
    }
  }

  private static float tickDelta() {
    return MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false);
  }

  private static void draw(
      final MatrixStack.Entry matrix,
      final VertexConsumerProvider consumers,
      final Flash flash,
      final Vector3f at) {
    final Quaternionf facing =
        new Quaternionf(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation())
            .rotateZ(flash.roll());
    final float half = flash.halfWidth(tickDelta());
    final VertexConsumer buffer =
        consumers.getBuffer(
            RenderLayer.getEntityTranslucentEmissiveNoOutline(flash.payload().texture()));
    corner(matrix, buffer, facing, at, half, -1.0F, -1.0F);
    corner(matrix, buffer, facing, at, half, 1.0F, -1.0F);
    corner(matrix, buffer, facing, at, half, 1.0F, 1.0F);
    corner(matrix, buffer, facing, at, half, -1.0F, 1.0F);
  }

  private static void corner(
      final MatrixStack.Entry matrix,
      final VertexConsumer buffer,
      final Quaternionf facing,
      final Vector3f at,
      final float half,
      final float x,
      final float y) {
    final Vector3f corner = facing.transform(new Vector3f(x * half, y * half, 0.0F)).add(at);
    buffer
        .vertex(matrix, corner.x, corner.y, corner.z)
        .color(0xFFFFFFFF)
        .texture((x + 1.0F) / 2.0F, (1.0F - y) / 2.0F)
        .overlay(OverlayTexture.DEFAULT_UV)
        .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
        .normal(matrix, 0.0F, 1.0F, 0.0F);
  }
}
