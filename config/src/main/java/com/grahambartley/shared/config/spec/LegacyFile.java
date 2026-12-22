package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.api.LegacyReader;

public record LegacyFile(String path, LegacyReader reader) {}
