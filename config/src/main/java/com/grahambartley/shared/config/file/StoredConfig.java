package com.grahambartley.shared.config.file;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.value.ConfigValues;
import java.io.IOException;

public final class StoredConfig {

  private final ConfigFile file;
  private volatile ConfigValues values;
  private final boolean locked;

  private StoredConfig(final ConfigFile file, final ConfigValues values, final boolean locked) {
    this.file = file;
    this.values = values;
    this.locked = locked;
  }

  public static StoredConfig load(final ConfigFile file) {
    final LoadResult result = file.load();
    result.warnings().forEach(warning -> Config.LOGGER.warn("{}", warning));
    if (result.needsWrite()) {
      try {
        file.save(result.values());
      } catch (IOException error) {
        Config.LOGGER.error("Could not write {}: {}", file.path(), error.getMessage());
      }
    }
    return new StoredConfig(file, result.values(), result.locked());
  }

  public ConfigValues values() {
    return values;
  }

  public boolean locked() {
    return locked;
  }

  public ConfigFile file() {
    return file;
  }

  public void commit(final ConfigValues next) throws IOException {
    if (locked) {
      throw new IOException(file.path() + " is from a newer version and is never overwritten");
    }
    file.save(next);
    this.values = next;
  }
}
