package com.grahambartley.shared.awareness.client.track;

import com.grahambartley.shared.awareness.client.look.EasedValue;
import com.grahambartley.shared.awareness.client.look.WedgeGeometry;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.network.WireEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class TrackedWatcher {

  private final WatcherRef ref;
  private Identifier channel;
  private int value;
  private AwarenessState state;
  private long removedAt = -1;
  private long alertedAt = -1;
  private final EasedValue length;
  private EasedValue yaw;
  private Vec3d marker;
  private Vec3d eyes;
  private BlockPos sentEyes;
  private boolean markerClear;
  private double distance;

  TrackedWatcher(final WireEntry entry, final long now) {
    this.ref = entry.watcher();
    this.length = EasedValue.of(WedgeGeometry.length(entry.value()));
    accept(entry, now);
  }

  void accept(final WireEntry entry, final long now) {
    if (entry.state() == AwarenessState.ALERTED && state != AwarenessState.ALERTED) {
      alertedAt = now;
    }
    channel = entry.channel();
    sentEyes = entry.eyes();
    value = entry.value();
    state = entry.state();
    removedAt = -1;
    length.aim(WedgeGeometry.length(value), now);
  }

  void remove(final long now) {
    if (removedAt < 0) {
      removedAt = now;
      length.aim(WedgeGeometry.length(0), now);
    }
  }

  public void place(final Vec3d markerAt, final Vec3d eyesAt, final double distanceToPlayer) {
    this.marker = markerAt;
    this.eyes = eyesAt;
    this.distance = distanceToPlayer;
  }

  public void aimYaw(final float yawDegrees, final float now) {
    if (yaw == null) {
      yaw = EasedValue.angle(yawDegrees);
    } else {
      yaw.aim(yawDegrees, now);
    }
  }

  public void markerClear(final boolean clear) {
    this.markerClear = clear;
  }

  public WatcherRef ref() {
    return ref;
  }

  public Identifier channel() {
    return channel;
  }

  public int value() {
    return removed() ? 0 : value;
  }

  public AwarenessState state() {
    return state;
  }

  public boolean removed() {
    return removedAt >= 0;
  }

  public long removedAt() {
    return removedAt;
  }

  public long alertedAt() {
    return alertedAt;
  }

  public float length(final float now) {
    return length.at(now);
  }

  public float yaw(final float now) {
    return yaw == null ? 0.0F : yaw.at(now);
  }

  public boolean placed() {
    return marker != null;
  }

  public Vec3d marker() {
    return marker;
  }

  public Vec3d eyes() {
    return eyes;
  }

  public BlockPos sentEyes() {
    return sentEyes;
  }

  public boolean markerClear() {
    return markerClear;
  }

  public double distance() {
    return distance;
  }
}
