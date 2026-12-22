package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;

public final class AwarenessConfig {

  public static final Setting<Boolean> MARKERS = Setting.bool("awarenessMarkers", true);
  public static final Setting<Boolean> WEDGES = Setting.bool("awarenessWedges", true);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Awareness.MOD_ID)
          .add(ConfigSection.client("hud", MARKERS, WEDGES).jsonKey(""))
          .clientCommandRoot("awareness")
          .build();

  private AwarenessConfig() {}
}
