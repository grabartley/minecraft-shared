package com.grahambartley.shared.guns.rule;

public record RecoilKick(float up, float side) {

  public static final RecoilKick NONE = new RecoilKick(0.0F, 0.0F);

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

  public boolean none() {
    return up == 0.0F && side == 0.0F;
  }
}
