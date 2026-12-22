package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.state.Adoptions;
import net.minecraft.util.Identifier;

public final class GunMigration {

  private GunMigration() {}

  public static void adoptComponent(final Identifier id) {
    Adoptions.component(id);
  }

  public static void adoptSettings(final LegacySettings settings) {
    Adoptions.settings(settings);
  }
}
