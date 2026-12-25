package com.grahambartley.shared.config.file;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.minecraft.text.Text;

public final class StoredConfig {

  private final ConfigFile file;
  private volatile SettingValues values;
  private final boolean locked;

  private StoredConfig(final ConfigFile file, final SettingValues values, final boolean locked) {
    this.file = file;
    this.values = values;
    this.locked = locked;
  }

  public static StoredConfig load(final ConfigFile file) {
    final ConfigFile.LoadResult result = file.load();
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

  public SettingValues values() {
    return values;
  }

  public boolean locked() {
    return locked;
  }

  void commit(final SettingValues next) throws IOException {
    if (locked) {
      throw new IOException(file.path() + " is from a newer version and is never overwritten");
    }
    file.save(next);
    this.values = next;
  }

  public synchronized EditOutcome edit(
      final List<DeclaredSetting<?>> scope,
      final Map<DeclaredSetting<?>, Object> edits,
      final String failedKey) {
    if (locked) {
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.newer_file")));
    }
    final EditOutcome outcome = ConfigEdits.apply(scope, values, edits);
    if (!(outcome instanceof EditOutcome.Accepted accepted) || accepted.changed().isEmpty()) {
      return outcome;
    }
    try {
      commit(accepted.values());
    } catch (IOException error) {
      Config.LOGGER.error("Could not save {}: {}", file.path(), error.getMessage());
      return new EditOutcome.Rejected(Text.translatable(Config.key(failedKey)));
    }
    accepted.changed().forEach(setting -> setting.changed(accepted.values().raw(setting)));
    return outcome;
  }
}
