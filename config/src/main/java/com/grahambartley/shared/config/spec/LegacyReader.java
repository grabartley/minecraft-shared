package com.grahambartley.shared.config.spec;

import com.google.gson.JsonObject;
import java.util.Optional;

@FunctionalInterface
public interface LegacyReader {

  Optional<JsonObject> read(JsonObject old);
}
