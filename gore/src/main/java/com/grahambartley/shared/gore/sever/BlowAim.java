package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.api.BodyPart;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class BlowAim {

  enum Aim {
    LINE_OF_SIGHT,
    IMPACT,
    MOB_WEIGHTS,
    RANDOM_LIMB;

    static Aim of(
        final boolean blast,
        final boolean direct,
        final boolean projectile,
        final boolean playerAttacker) {
      if (blast) {
        return RANDOM_LIMB;
      }
      if (projectile) {
        return IMPACT;
      }
      if (!direct) {
        return RANDOM_LIMB;
      }
      return playerAttacker ? LINE_OF_SIGHT : MOB_WEIGHTS;
    }
  }

  static final double REACH = 8.0;

  private BlowAim() {}

  public static Optional<BodyPart> aimed(
      final LivingEntity victim,
      final DamageSource source,
      final BodyZones zones,
      final Random random) {
    final Entity direct = source.getSource();
    final Entity attacker = source.getAttacker();
    return switch (Aim.of(
        BlowReading.blast(source),
        source.isDirect(),
        direct instanceof ProjectileEntity,
        attacker instanceof PlayerEntity)) {
      case LINE_OF_SIGHT -> {
        final Vec3d eye = attacker.getEyePos();
        yield part(
            zones,
            victim.getBoundingBox(),
            eye,
            eye.add(attacker.getRotationVec(1.0F).multiply(REACH)),
            victim.getBodyYaw());
      }
      case IMPACT ->
          part(zones, victim.getBoundingBox(), impact(victim, direct), victim.getBodyYaw());
      case MOB_WEIGHTS -> Optional.of(zones.weighted(random.nextDouble()));
      case RANDOM_LIMB -> {
        final List<BodyPart> limbs = BodyPart.limbs();
        yield Optional.of(limbs.get(random.nextInt(limbs.size())));
      }
    };
  }

  public static Vec3d impact(final LivingEntity victim, final Entity projectile) {
    final Vec3d at = projectile.getPos();
    final Vec3d step = projectile.getVelocity();
    return meet(victim.getBoundingBox(), at.subtract(step), at.add(step.multiply(2.0)));
  }

  static Optional<BodyPart> part(
      final BodyZones zones,
      final Box body,
      final Vec3d from,
      final Vec3d to,
      final float bodyYaw) {
    return part(zones, body, meet(body, from, to), bodyYaw);
  }

  private static Optional<BodyPart> part(
      final BodyZones zones, final Box body, final Vec3d point, final float bodyYaw) {
    return zones.at(height(body, point), side(body, point, bodyYaw));
  }

  static Vec3d meet(final Box body, final Vec3d from, final Vec3d to) {
    return body.raycast(from, to).orElseGet(() -> nearest(body, from, to));
  }

  static Vec3d nearest(final Box body, final Vec3d from, final Vec3d to) {
    final Vec3d line = to.subtract(from);
    final double length = line.lengthSquared();
    final double t =
        length == 0.0
            ? 0.0
            : MathHelper.clamp(body.getCenter().subtract(from).dotProduct(line) / length, 0.0, 1.0);
    final Vec3d onLine = from.add(line.multiply(t));
    return new Vec3d(
        MathHelper.clamp(onLine.x, body.minX, body.maxX),
        MathHelper.clamp(onLine.y, body.minY, body.maxY),
        MathHelper.clamp(onLine.z, body.minZ, body.maxZ));
  }

  static double height(final Box body, final Vec3d point) {
    final double tall = body.getLengthY();
    return tall <= 0.0 ? 0.5 : MathHelper.clamp((point.y - body.minY) / tall, 0.0, 1.0);
  }

  static double side(final Box body, final Vec3d point, final float bodyYaw) {
    final double halfWidth = body.getLengthX() / 2.0;
    if (halfWidth <= 0.0) {
      return 0.0;
    }
    final Vec3d center = body.getCenter();
    final Vec3d right = BodyZones.right(bodyYaw);
    return ((point.x - center.x) * right.x + (point.z - center.z) * right.z) / halfWidth;
  }
}
