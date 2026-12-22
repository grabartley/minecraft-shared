package com.grahambartley.shared.awareness.search;

import net.minecraft.util.math.Vec3d;

public final class SearchRoutine {

  public static final int TURNS = 4;
  public static final int TURN_TICKS = 25;
  public static final float TURN_DEGREES = 90.0f;

  private Step step = Step.DONE;
  private Vec3d spot;
  private float firstYaw;
  private int looked;

  public Step step() {
    return step;
  }

  public Vec3d spot() {
    return spot;
  }

  public void walkTo(final Vec3d to) {
    spot = to;
    step = Step.WALK;
    looked = 0;
  }

  public void arrived(final float yaw) {
    if (step == Step.WALK) {
      step = Step.LOOK;
      firstYaw = yaw;
      looked = 0;
    }
  }

  public void tickLook() {
    if (step == Step.LOOK) {
      looked++;
      if (looked >= TURNS * TURN_TICKS) {
        step = Step.RETURN;
      }
    }
  }

  public float lookYaw() {
    return firstYaw + TURN_DEGREES * Math.min(looked / TURN_TICKS, TURNS - 1);
  }

  public void home() {
    if (step == Step.RETURN) {
      step = Step.DONE;
    }
  }

  public void stop() {
    step = Step.DONE;
    spot = null;
    looked = 0;
  }

  public enum Step {
    WALK,
    LOOK,
    RETURN,
    DONE
  }
}
