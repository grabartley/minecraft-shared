package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.effect.Beam;
import com.grahambartley.shared.guns.effect.HeldEffects;
import com.grahambartley.shared.guns.effect.LaserBeams;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Vec3d;

final class LaserLines {

  static final double WIDTH = 0.006;
  static final double DOT_WIDTH = 0.03;
  static final double OFF_THE_SURFACE = 0.02;
  static final int BEAM_ALPHA = 150;
  static final int DOT_ALPHA = 255;

  private LaserLines() {}

  static void draw(final WorldRenderContext context, final VertexConsumer buffer) {
    for (final Entity entity : context.world().getEntities()) {
      if (entity instanceof LivingEntity holder && LaserBeams.shown(holder)) {
        for (final Hand hand : Hand.values()) {
          final Optional<GunEffects.Laser> laser = HeldEffects.of(holder, hand).laser();
          if (laser.isPresent()) {
            draw(context, buffer, holder, hand, laser.get());
          }
        }
      }
    }
    LaserMuzzles.forget();
  }

  private static void draw(
      final WorldRenderContext context,
      final VertexConsumer buffer,
      final LivingEntity holder,
      final Hand hand,
      final GunEffects.Laser laser) {
    final float tickDelta =
        context
            .tickCounter()
            .getTickDelta(!context.world().getTickManager().shouldSkipTick(holder));
    final Beam beam = Beam.first(holder, hand, laser.range(), tickDelta);
    final Vec3d camera = context.camera().getPos();
    final Vec3d from =
        LaserMuzzles.fromCamera(holder, hand)
            .map(barrel -> beam.outOfBlocks(holder, barrel.add(camera)))
            .orElseGet(() -> beam.seenFrom(OwnView.of(holder)))
            .subtract(camera);
    final Vec3d to = beam.to().subtract(camera);
    LineBrush.line(
        context.matrixStack().peek(),
        buffer,
        from,
        to,
        WIDTH,
        ColorHelper.Argb.withAlpha(BEAM_ALPHA, laser.color()));
    if (beam.block() != null || beam.target() != null) {
      LineBrush.dot(
          context.matrixStack().peek(),
          buffer,
          to.subtract(to.normalize().multiply(OFF_THE_SURFACE)),
          new Vec3d(context.camera().getVerticalPlane()),
          DOT_WIDTH,
          ColorHelper.Argb.withAlpha(DOT_ALPHA, laser.color()));
    }
  }
}
