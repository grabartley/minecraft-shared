package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.RuntimeNames;
import com.grahambartley.shared.config.spec.Declared;
import java.util.List;
import java.util.function.Supplier;

public final class RuntimeOptions {

  private RuntimeOptions() {}

  public static void register(final Setting<String> setting, final Supplier<List<String>> names) {
    RuntimeNames.register(Declared.setting(setting), names);
  }
}
