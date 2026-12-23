package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.FlashPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MuzzleFlashes {

  static final double PIXELS = 16.0;

  private static final List<Flash> FLASHES = new ArrayList<>();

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
      FLASHES.removeIf(flash -> flash.over(0.0F));
    }
  }

  static void reset() {
    FLASHES.clear();
  }

  public static void inHand(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices,
      final VertexConsumerProvider consumers) {
    if (FLASHES.isEmpty() || !hand(mode)) {
      return;
    }
    final boolean mainHand = Muzzle.rightArm(holder.getMainArm(), Hand.MAIN_HAND) != leftHanded;
    for (final Flash flash : FLASHES) {
      final FlashPayload payload = flash.payload();
      if (payload.holder() == holder.getId()
          && payload.mainHand() == mainHand
          && payload.barrel().isPresent()) {
        draw(
            new MatrixStack().peek(),
            consumers,
            flash,
            onModel(holder, stack, mode, leftHanded, matrices, payload.barrel().get()));
        flash.drawnInHand();
      }
    }
  }

  private static boolean hand(final ModelTransformationMode mode) {
    return mode.isFirstPerson()
        || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
        || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
  }

  private static Vector3f onModel(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices,
      final Vec3d pixels) {
    matrices.push();
    MinecraftClient.getInstance()
        .getItemRenderer()
        .getModel(stack, holder.getWorld(), holder, holder.getId() + mode.ordinal())
        .getTransformation()
        .getTransformation(mode)
        .apply(leftHanded, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    final Vector3f at =
        matrices
            .peek()
            .getPositionMatrix()
            .transformPosition(pixels.multiply(1.0 / PIXELS).toVector3f());
    matrices.pop();
    return at;
  }

  static void draw(final WorldRenderContext context) {
    for (final Flash flash : FLASHES) {
      flash.see(tickDelta());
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
                          holder.getMainArm(), payload.mainHand() ? Hand.MAIN_HAND : Hand.OFF_HAND),
                      holder.isInSwimmingPose()))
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
    final float tickDelta = tickDelta();
    flash.see(tickDelta);
    if (flash.over(tickDelta)) {
      return;
    }
    final Quaternionf facing =
        new Quaternionf(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation())
            .rotateZ(flash.roll());
    final float zoom = Math.abs(RenderSystem.getProjectionMatrix().m11());
    final float half =
        flash.halfWidth(
            tickDelta,
            matrix.getPositionMatrix().transformPosition(at, new Vector3f()).length(),
            zoom);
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
