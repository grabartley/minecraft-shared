package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.client.option.GoreLevelStore;

public final class GoreConfig {

  public static final Setting<GoreLevel> LEVEL =
      Setting.choice(GoreLevelStore.GORE, GoreLevel.FULL).onChange(GoreLevelStore::changed);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Gore.MOD_ID)
          .add(ConfigSection.client("display", LEVEL).jsonKey("").langKey("gb_gore.client"))
          .clientCommandRoot("goreclient")
          .build();

  private GoreConfig() {}
}
