package com.grahambartley.shared.config.file;

import com.grahambartley.shared.config.value.ConfigValues;
import java.util.List;

public record LoadResult(
    ConfigValues values, boolean needsWrite, boolean locked, List<String> warnings) {

  public LoadResult {
    warnings = List.copyOf(warnings);
  }
}
