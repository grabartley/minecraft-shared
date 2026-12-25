package com.grahambartley.shared.guns.client;

import java.util.Optional;
import net.minecraft.client.render.model.BakedModel;
import org.jetbrains.annotations.Nullable;

public final class DrawnModel {

  private static boolean watching;
  @Nullable private static BakedModel drawn;

  private DrawnModel() {}

  public static void watch() {
    watching = true;
    drawn = null;
  }

  public static void draws(final BakedModel model) {
    if (watching) {
      watching = false;
      drawn = model;
    }
  }

  public static Optional<BakedModel> take() {
    final Optional<BakedModel> taken = Optional.ofNullable(drawn);
    watching = false;
    drawn = null;
    return taken;
  }
}
