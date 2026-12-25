package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.Gore;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

public final class PlayerRig {

  public static final float VANILLA_SCALE = 0.9375F;

  private PlayerRig() {}

  public static Identifier geo(final SkinTextures skin) {
    return geo(skin.model() == SkinTextures.Model.SLIM);
  }

  public static Identifier geo(final boolean slim) {
    return Gore.id("geo/entity/player_" + (slim ? "slim" : "wide") + ".geo.json");
  }
}
