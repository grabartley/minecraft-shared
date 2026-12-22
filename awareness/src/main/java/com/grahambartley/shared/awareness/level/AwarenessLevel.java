package com.grahambartley.shared.awareness.level;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.LastSighting;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.Vec3d;

public final class AwarenessLevel {

  public static final double MAX = 100.0;
  public static final double HALF = 50.0;
  public static final long UNTIL_RELEASED = Long.MAX_VALUE;

  private static final long NO_HOLD = Long.MIN_VALUE;

  private double value;
  private long lastNotice;
  private long holdUntil = NO_HOLD;
  private final EnumSet<Crossing> unsent = EnumSet.noneOf(Crossing.class);
  private LastSighting lastSighting;

  public double value() {
    return value;
  }

  public Set<Crossing> add(final double amount, final long now) {
    if (!(amount >= 0.0) || !Double.isFinite(amount)) {
      throw new IllegalArgumentException("Awareness can only be added to by 0 or more: " + amount);
    }
    return set(value + amount, now);
  }

  public Set<Crossing> set(final double target, final long now) {
    if (!Double.isFinite(target)) {
      throw new IllegalArgumentException("Awareness must be a finite number: " + target);
    }
    final double before = value;
    value = Math.clamp(target, 0.0, MAX);
    if (value > 0.0 && value >= before) {
      lastNotice = now;
    }
    if (value < MAX) {
      holdUntil = NO_HOLD;
    }
    final Set<Crossing> crossed = Crossing.between(before, value);
    unsent.addAll(crossed);
    return crossed;
  }

  public void saw(final Vec3d at, final long now) {
    lastSighting = new LastSighting(at, now, value);
  }

  public Optional<LastSighting> lastSighting() {
    return Optional.ofNullable(lastSighting);
  }

  public Set<Crossing> takeCrossings() {
    final Set<Crossing> taken = Set.copyOf(unsent);
    unsent.clear();
    return taken;
  }

  public Set<Crossing> hold(final long ticks, final long now) {
    if (ticks < 0) {
      throw new IllegalArgumentException("A hold must not be negative: " + ticks);
    }
    final long until = ticks >= UNTIL_RELEASED - now ? UNTIL_RELEASED : now + ticks;
    holdUntil = Math.max(holdUntil, until);
    return set(MAX, now);
  }

  public Set<Crossing> holdUntilReleased(final long now) {
    return hold(UNTIL_RELEASED, now);
  }

  public void release() {
    holdUntil = NO_HOLD;
  }

  public boolean held(final long now) {
    return now < holdUntil;
  }

  public boolean falling(final long now, final FallRule rule) {
    return value > 0.0 && !held(now) && now - lastNotice >= rule.quietTicks();
  }

  public AwarenessState state(final long now, final FallRule rule) {
    if (value <= 0.0) {
      return AwarenessState.CALM;
    }
    if (value >= MAX) {
      return AwarenessState.ALERTED;
    }
    return falling(now, rule) ? AwarenessState.SEARCHING : AwarenessState.SUSPICIOUS;
  }

  public void tick(final long now, final FallRule rule) {
    if (falling(now, rule)) {
      value = Math.max(0.0, value - rule.fallPerTick());
    }
  }

  public boolean calm() {
    return value <= 0.0;
  }
}
