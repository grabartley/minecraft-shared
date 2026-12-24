package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.settings.GunSettingsCommand;

public final class GunsConfig {

  public static final Setting<Boolean> AIM_TOGGLE = Setting.bool("aimToggle", false);

  public static final Setting<Integer> CAMERA_SHAKE =
      Setting.integer("cameraShake", 100, 0, 100).unit(SettingUnit.PERCENT);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Guns.MOD_ID)
          .add(ConfigSection.client("controls", AIM_TOGGLE, CAMERA_SHAKE).jsonKey(""))
          .clientCommandRoot(GunSettingsCommand.ROOT + "client")
          .build();

  private GunsConfig() {}
}
