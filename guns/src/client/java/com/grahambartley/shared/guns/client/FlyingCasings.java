package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.network.CasingPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

final class FlyingCasings {

  static final int MOST = 128;
  static final double SIZE = 0.06;
  static final double ALONG_GUN = 0.4;
  static final double SIDEWAYS = 0.14;
  static final double UPWARDS = 0.16;
  static final double DROPPED = 0.03;
  static final double SCATTER = 0.03;
  static final float SCALE = 0.5F;

  private record Waiting(CasingPayload payload, int ticks) {}

  private record Flying(CasingFlight flight, ItemStack stack, Identifier sound, float yaw) {}

  private record FadingVertices(VertexConsumer inner, float alpha) implements VertexConsumer {

    @Override
    public VertexConsumer vertex(final float x, final float y, final float z) {
      inner.vertex(x, y, z);
      return this;
    }

    @Override
    public VertexConsumer color(final int red, final int green, final int blue, final int opacity) {
      inner.color(red, green, blue, Math.round(opacity * alpha));
      return this;
    }

    @Override
    public VertexConsumer texture(final float u, final float v) {
      inner.texture(u, v);
      return this;
    }

    @Override
    public VertexConsumer overlay(final int u, final int v) {
      inner.overlay(u, v);
      return this;
    }

    @Override
    public VertexConsumer light(final int u, final int v) {
      inner.light(u, v);
      return this;
    }

    @Override
    public VertexConsumer normal(final float x, final float y, final float z) {
      inner.normal(x, y, z);
      return this;
    }
  }

  private static final List<Waiting> WAITING = new ArrayList<>();
  private static final Deque<Flying> FLYING = new ArrayDeque<>();

  private FlyingCasings() {}

  static void add(final MinecraftClient client, final CasingPayload payload) {
    if (payload.delay() > 0) {
      WAITING.add(new Waiting(payload, payload.delay()));
    } else if (client.world != null) {
      throwOut(client.world, payload);
    }
  }

  static void reset() {
    WAITING.clear();
    FLYING.clear();
  }

  static void tick(final MinecraftClient client) {
    if (client.world == null || client.isPaused()) {
      return;
    }
    WAITING.replaceAll(waiting -> new Waiting(waiting.payload(), waiting.ticks() - 1));
    WAITING.stream()
        .filter(waiting -> waiting.ticks() <= 0)
        .forEach(waiting -> throwOut(client.world, waiting.payload()));
    WAITING.removeIf(waiting -> waiting.ticks() <= 0);
    final CasingFlight.Room room = room(client.world);
    for (final Flying casing : FLYING) {
      final float clink = casing.flight().tick(room);
      if (clink > 0.0F && !GunNoise.silent(casing.sound())) {
        final Vec3d at = casing.flight().at(1.0F);
        client.world.playSound(
            at.x,
            at.y,
            at.z,
            SoundEvent.of(casing.sound()),
            SoundCategory.PLAYERS,
            clink,
            GunNoise.variedPitch(client.world.random),
            false);
      }
    }
    FLYING.removeIf(casing -> casing.flight().over());
  }

  private static CasingFlight.Room room(final ClientWorld world) {
    return new CasingFlight.Room() {
      @Override
      public Vec3d moved(final Vec3d from, final Vec3d move) {
        return Entity.adjustMovementForCollisions(
            null, move, Box.of(from, SIZE, SIZE, SIZE), world, List.of());
      }

      @Override
      public boolean wet(final Vec3d at) {
        return !world.getFluidState(BlockPos.ofFloored(at)).isEmpty();
      }
    };
  }

  private static void throwOut(final ClientWorld world, final CasingPayload payload) {
    if (!(world.getEntityById(payload.holder()) instanceof LivingEntity holder)) {
      return;
    }
    final Hand hand = payload.mainHand() ? Hand.MAIN_HAND : Hand.OFF_HAND;
    final Vec3d from =
        MuzzlePoints.ofShot(holder, hand)
            .seen(OwnView.of(holder))
            .subtract(holder.getRotationVector().multiply(Muzzle.REACH - ALONG_GUN));
    final Random random = world.random;
    for (int casing = 0; casing < payload.count(); casing++) {
      final Vec3d scatter =
          new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
              .multiply(SCATTER);
      if (FLYING.size() >= MOST) {
        FLYING.removeFirst();
      }
      FLYING.addLast(
          new Flying(
              new CasingFlight(
                  from, holder.getVelocity().add(push(holder, payload.dropped())).add(scatter)),
              new ItemStack(payload.item()),
              payload.sound(),
              random.nextFloat() * MathHelper.TAU));
    }
  }

  private static Vec3d push(final LivingEntity holder, final boolean dropped) {
    if (dropped) {
      return new Vec3d(0.0, -DROPPED, 0.0);
    }
    return Muzzle.right(holder.getYaw()).multiply(SIDEWAYS).add(0.0, UPWARDS, 0.0);
  }

  private static RenderLayer seeThrough(final RenderLayer layer) {
    return layer == TexturedRenderLayers.getEntityCutout()
        ? TexturedRenderLayers.getEntityTranslucentCull()
        : layer;
  }

  static void draw(final WorldRenderContext context) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final Vec3d camera = context.camera().getPos();
    final float tickDelta = context.tickCounter().getTickDelta(false);
    final MatrixStack matrices = context.matrixStack();
    for (final Flying casing : FLYING) {
      final CasingFlight flight = casing.flight();
      final Vec3d at = flight.at(tickDelta);
      final float alpha = flight.alpha(tickDelta);
      final VertexConsumerProvider consumers =
          alpha >= 1.0F
              ? context.consumers()
              : layer ->
                  new FadingVertices(context.consumers().getBuffer(seeThrough(layer)), alpha);
      matrices.push();
      matrices.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
      matrices.multiply(RotationAxis.POSITIVE_Y.rotation(casing.yaw()));
      matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(flight.spin(tickDelta)));
      matrices.scale(SCALE, SCALE, SCALE);
      client
          .getItemRenderer()
          .renderItem(
              casing.stack(),
              ModelTransformationMode.GROUND,
              WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at)),
              OverlayTexture.DEFAULT_UV,
              matrices,
              consumers,
              context.world(),
              0);
      matrices.pop();
    }
  }
}
