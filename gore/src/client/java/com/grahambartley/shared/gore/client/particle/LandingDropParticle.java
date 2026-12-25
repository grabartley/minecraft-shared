package com.grahambartley.shared.gore.client.particle;

import java.util.Optional;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public abstract class LandingDropParticle extends SpriteBillboardParticle {

  protected LandingDropParticle(
      final ClientWorld world,
      final Vec3d at,
      final Vec3d velocity,
      final float gravity,
      final int maxAge) {
    super(world, at.x, at.y, at.z);
    this.velocityX = velocity.x;
    this.velocityY = velocity.y;
    this.velocityZ = velocity.z;
    this.gravityStrength = gravity;
    this.maxAge = maxAge;
  }

  protected abstract boolean sticksTo(Direction face);

  protected abstract void land(Direction face, Vec3d contact);

  @Override
  public void tick() {
    final double beforeX = velocityX;
    final double beforeZ = velocityZ;
    super.tick();
    if (dead) {
      return;
    }
    landedOn(onGround, beforeX, velocityX, beforeZ, velocityZ)
        .filter(this::sticksTo)
        .ifPresent(
            face -> {
              land(face, contact(new Vec3d(x, y, z), face, getBoundingBox().getLengthX() / 2.0));
              markDead();
            });
  }

  @Override
  public ParticleTextureSheet getType() {
    return ParticleTextureSheet.PARTICLE_SHEET_OPAQUE;
  }

  static Optional<Direction> landedOn(
      final boolean onGround,
      final double beforeX,
      final double afterX,
      final double beforeZ,
      final double afterZ) {
    if (onGround) {
      return Optional.of(Direction.UP);
    }
    if (beforeX != 0.0 && afterX == 0.0) {
      return Optional.of(beforeX > 0.0 ? Direction.WEST : Direction.EAST);
    }
    if (beforeZ != 0.0 && afterZ == 0.0) {
      return Optional.of(beforeZ > 0.0 ? Direction.NORTH : Direction.SOUTH);
    }
    return Optional.empty();
  }

  static Vec3d contact(final Vec3d centre, final Direction face, final double halfWidth) {
    if (face.getAxis() == Direction.Axis.Y) {
      return centre;
    }
    return centre.subtract(face.getOffsetX() * halfWidth, 0.0, face.getOffsetZ() * halfWidth);
  }
}
