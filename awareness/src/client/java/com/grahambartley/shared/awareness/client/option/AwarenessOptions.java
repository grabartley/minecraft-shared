package com.grahambartley.shared.awareness.client.option;

import com.grahambartley.shared.awareness.option.AwarenessConfig;
import com.grahambartley.shared.config.client.ClientConfigs;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.Setting;
import java.util.Map;

public final class AwarenessOptions {

  private AwarenessOptions() {}

  public static boolean markers() {
    return ClientConfigs.value(AwarenessConfig.MARKERS);
  }

  public static boolean wedges() {
    return ClientConfigs.value(AwarenessConfig.WEDGES);
  }

  public static EditOutcome setMarkers(final boolean shown) {
    return set(AwarenessConfig.MARKERS, shown);
  }

  public static EditOutcome setWedges(final boolean shown) {
    return set(AwarenessConfig.WEDGES, shown);
  }

  private static EditOutcome set(final Setting<Boolean> setting, final boolean shown) {
    return ClientConfigs.edit(AwarenessConfig.SPEC, Map.of(setting, shown));
  }
}
