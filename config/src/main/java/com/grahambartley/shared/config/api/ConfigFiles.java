package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.Declared;
import java.nio.file.Path;

public final class ConfigFiles {

  private ConfigFiles() {}

  public static ConfigValues loadWorld(final ConfigSpec spec, final Path worldRoot) {
    return StoredConfig.load(ConfigFile.world(Declared.spec(spec), worldRoot)).values();
  }

  public static ConfigValues loadClient(final ConfigSpec spec, final Path configDir) {
    return StoredConfig.load(ConfigFile.client(Declared.spec(spec), configDir)).values();
  }
}
