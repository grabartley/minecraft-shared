package com.grahambartley.shared.guns.rule;

public record RecoilKick(float up, float side) {

  public static RecoilKick of(
      final double recoil,
      final double sideShare,
      final double sneakScale,
      final boolean sneaking,
      final double random) {
    final double scale = sneaking ? sneakScale : 1.0;
    final double side = (Math.clamp(random, 0.0, 1.0) * 2.0 - 1.0) * recoil * sideShare;
    return new RecoilKick((float) (recoil * scale), (float) (side * scale));
  }
}
