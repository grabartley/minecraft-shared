package com.grahambartley.shared.config.network;

import java.util.Map;

public record WireBatch(String modId, int requestId, boolean full, Map<String, WireValue> values) {

  public WireBatch {
    values = Map.copyOf(values);
  }
}
