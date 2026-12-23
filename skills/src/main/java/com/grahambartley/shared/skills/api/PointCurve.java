package com.grahambartley.shared.skills.api;

public record PointCurve(int firstCost, double risePercent) {

  public static final int MAX_COST = 1_000_000_000;

  public PointCurve {
    if (firstCost < 1 || firstCost > MAX_COST) {
      throw new IllegalArgumentException("First cost must be 1 to " + MAX_COST + ": " + firstCost);
    }
    if (!Double.isFinite(risePercent) || risePercent < 0.0) {
      throw new IllegalArgumentException("Rise must be 0 or more: " + risePercent);
    }
  }

  public int cost(final int pointsEarned) {
    final double cost = firstCost * Math.pow(1.0 + risePercent / 100.0, Math.max(0, pointsEarned));
    return (int) Math.max(1L, Math.min(MAX_COST, Math.round(cost)));
  }
}
