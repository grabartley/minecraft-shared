package com.grahambartley.shared.guns.settings;

import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.guns.Guns;

public final class GunsConfig {

  public static final Setting<Boolean> AIM_TOGGLE = Setting.bool("aimToggle", false);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Guns.MOD_ID)
          .add(ConfigSection.client("controls", AIM_TOGGLE).jsonKey(""))
          .clientCommandRoot(GunSettingsCommand.ROOT + "client")
          .build();

  private GunsConfig() {}
}
