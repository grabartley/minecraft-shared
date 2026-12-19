package com.grahambartley.shared.awareness.option;

import com.grahambartley.shared.awareness.Awareness;
import com.grahambartley.shared.config.spec.ConfigSection;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;

public final class AwarenessConfig {

  public static final String COMMAND_ROOT = "awareness";

  public static final Setting<Boolean> MARKERS = Setting.bool("awarenessMarkers", true);
  public static final Setting<Boolean> WEDGES = Setting.bool("awarenessWedges", true);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(Awareness.MOD_ID)
          .add(ConfigSection.client("hud", MARKERS, WEDGES).jsonKey(""))
          .clientCommandRoot(COMMAND_ROOT)
          .build();

  private AwarenessConfig() {}
}
