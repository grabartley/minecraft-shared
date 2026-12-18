package com.grahambartley.shared.gradle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

public final class SideSafety {

  private SideSafety() {}

  public static List<String> violations(
      Map<String, String> sourcesByPath, List<String> clientOnlyReferences) {
    SortedMap<String, String> sorted = new TreeMap<>(sourcesByPath);
    List<String> violations = new ArrayList<>();
    sorted.forEach(
        (path, source) -> {
          for (String reference : clientOnlyReferences) {
            if (source.contains(reference)) {
              violations.add(path + ": contains '" + reference + "'");
            }
          }
        });
    return violations;
  }
}
