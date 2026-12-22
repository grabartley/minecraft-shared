package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.client.api.ClipVariable;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import software.bernie.geckolib.loading.math.MathParser;

public final class ClipVariables {

  static final String PREFIX = "variable.";

  private static final Map<String, ClipVariable> VALUES = new HashMap<>();

  private ClipVariables() {}

  public static void define(final String name, final ClipVariable value) {
    if (!name.startsWith(PREFIX)) {
      throw new IllegalArgumentException(
          "A clip variable is named '" + PREFIX + "something', not '" + name + "'");
    }
    VALUES.put(name, value);
  }

  public static void readFor(final AbstractClientPlayerEntity player, final float tickDelta) {
    VALUES.forEach(
        (name, value) -> {
          final double now = value.of(player, tickDelta);
          MathParser.setVariable(name, () -> now);
        });
  }
}
