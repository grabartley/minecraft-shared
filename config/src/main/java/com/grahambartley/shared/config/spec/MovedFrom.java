package com.grahambartley.shared.config.spec;

public record MovedFrom(String section, String key) {

  public JsonPath path() {
    return JsonPath.of(section, key);
  }
}
