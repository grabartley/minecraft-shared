package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.client.screen.ConfigScreen;
import com.grahambartley.shared.config.spec.Declared;
import java.util.Arrays;
import net.minecraft.client.gui.screen.Screen;

public final class ConfigScreens {

  private ConfigScreens() {}

  public static Screen create(final ConfigSpec spec, final Screen parent) {
    return create(spec, parent, new ConfigSpec[0]);
  }

  public static Screen create(
      final ConfigSpec spec, final Screen parent, final ConfigSpec... modules) {
    return new ConfigScreen(
        Declared.spec(spec), Arrays.stream(modules).map(Declared::spec).toList(), parent);
  }
}
