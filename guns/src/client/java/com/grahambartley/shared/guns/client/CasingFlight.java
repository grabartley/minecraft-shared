package com.grahambartley.shared.guns.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class CasingFlight {

  interface Room {

    Vec3d moved(Vec3d from, Vec3d move);

    boolean wet(Vec3d at);
  }

  static final double GRAVITY = 0.04;
  static final double WET_GRAVITY = 0.01;
  static final double DRAG = 0.98;
  static final double WET_DRAG = 0.8;
  static final double BOUNCE = 0.4;
  static final double GRIP = 0.6;
  static final double RESTS_BELOW = 0.08;
  static final double LOUD_AT = 0.4;
  static final int LIES_TICKS = 60;
  static final int FADE_TICKS = 10;
  static final float SPIN = 40.0F;
  static final float FLAT = 90.0F;

  private Vec3d lastPos;
  private Vec3d pos;
  private Vec3d velocity;
  private float lastSpin;
  private float spin;
  private boolean resting;
  private int age;

  CasingFlight(final Vec3d pos, final Vec3d velocity) {
    this.lastPos = pos;
    this.pos = pos;
    this.velocity = velocity;
  }

  float tick(final Room room) {
    age++;
    lastPos = pos;
    lastSpin = spin;
    final boolean wet = room.wet(pos);
    final Vec3d pulled = velocity.subtract(0.0, wet ? WET_GRAVITY : GRAVITY, 0.0);
    final Vec3d move = room.moved(pos, pulled);
    pos = pos.add(move);
    final boolean landed = pulled.y < 0.0 && move.y > pulled.y;
    final double speed = -pulled.y;
    resting = landed && speed < RESTS_BELOW;
    velocity =
        new Vec3d(
                turned(pulled.x, move.x) * (landed ? GRIP : 1.0),
                resting ? 0.0 : turned(pulled.y, move.y),
                turned(pulled.z, move.z) * (landed ? GRIP : 1.0))
            .multiply(wet ? WET_DRAG : DRAG);
    spin = resting ? FLAT : spin + SPIN;
    if (resting) {
      lastSpin = FLAT;
    }
    return landed && !resting && !wet ? (float) Math.min(1.0, speed / LOUD_AT) : 0.0F;
  }

  private static double turned(final double wanted, final double moved) {
    return Math.abs(wanted - moved) < 1.0E-7 ? wanted : -wanted * BOUNCE;
  }

  boolean over() {
    return age >= LIES_TICKS + FADE_TICKS;
  }

  float alpha(final float tickDelta) {
    return Math.clamp((LIES_TICKS + FADE_TICKS - age - tickDelta) / FADE_TICKS, 0.0F, 1.0F);
  }

  boolean resting() {
    return resting;
  }

  Vec3d at(final float tickDelta) {
    return lastPos.lerp(pos, tickDelta);
  }

  float spin(final float tickDelta) {
    return MathHelper.lerp(tickDelta, lastSpin, spin);
  }
}
