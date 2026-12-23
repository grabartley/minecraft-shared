package com.grahambartley.shared.guns.rule;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.Vec3d;

public final class VolleyHits<T> {

  public record Struck<T>(T target, int pellets, double damage, Vec3d first, boolean head) {

    Struck<T> with(final Struck<T> more) {
      return new Struck<>(target, pellets + 1, damage + more.damage(), first, head || more.head());
    }

    public boolean knocks(final int knockbackPellets) {
      return pellets >= knockbackPellets;
    }
  }

  private final Map<T, Struck<T>> struck = new LinkedHashMap<>();

  public void land(final T target, final double damage, final Vec3d at, final boolean head) {
    if (damage <= 0.0) {
      return;
    }
    struck.merge(target, new Struck<>(target, 1, damage, at, head), Struck::with);
  }

  public Collection<Struck<T>> struck() {
    return struck.values();
  }

  public boolean isEmpty() {
    return struck.isEmpty();
  }
}
