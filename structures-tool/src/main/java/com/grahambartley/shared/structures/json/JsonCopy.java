package com.grahambartley.shared.structures.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonCopy {

  private JsonCopy() {}

  @SuppressWarnings("unchecked")
  public static <T> T deep(final T value) {
    if (value instanceof Map<?, ?> map) {
      final Map<Object, Object> copy = new LinkedHashMap<>();
      map.forEach((k, v) -> copy.put(k, deep(v)));
      return (T) copy;
    }
    if (value instanceof List<?> list) {
      final List<Object> copy = new ArrayList<>(list.size());
      list.forEach(v -> copy.add(deep(v)));
      return (T) copy;
    }
    return value;
  }
}
