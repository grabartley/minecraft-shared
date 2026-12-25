package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.client.screen.ScreenLinks;
import com.grahambartley.shared.config.spec.Declared;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;

@FunctionalInterface
public interface ScreenLink {

  static void register(final ConfigSpec spec, final String langKey, final ScreenLink link) {
    ScreenLinks.register(Declared.spec(spec), langKey, link);
  }

  static List<String> missingLangKeys(final String langKey, final Collection<String> present) {
    return ScreenLinks.missingLangKeys(langKey, present);
  }

  Screen open(Screen parent);
}
