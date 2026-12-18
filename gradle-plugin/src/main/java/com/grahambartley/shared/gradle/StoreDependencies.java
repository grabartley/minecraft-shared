package com.grahambartley.shared.gradle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class StoreDependencies {

  static final String FABRIC_API = "fabric-api";
  static final String GECKOLIB = "geckolib";
  static final Map<String, String> CURSEFORGE_SLUGS =
      Map.of("patchouli", "patchouli-fabric", "rei", "roughly-enough-items");

  record Dependency(String id, boolean required) {}

  private StoreDependencies() {}

  static List<Dependency> of(boolean usesGeckolib, List<String> required, List<String> optional) {
    Set<String> requiredIds = new LinkedHashSet<>();
    requiredIds.add(FABRIC_API);
    if (usesGeckolib) {
      requiredIds.add(GECKOLIB);
    }
    requiredIds.addAll(required);
    Set<String> optionalIds = new LinkedHashSet<>(optional);
    optionalIds.removeAll(requiredIds);

    List<Dependency> dependencies = new ArrayList<>();
    requiredIds.forEach(id -> dependencies.add(new Dependency(id, true)));
    optionalIds.forEach(id -> dependencies.add(new Dependency(id, false)));
    return dependencies;
  }

  static List<String> ids(List<Dependency> dependencies, boolean required) {
    return dependencies.stream()
        .filter(dependency -> dependency.required() == required)
        .map(Dependency::id)
        .toList();
  }

  static List<Dependency> onCurseforge(
      List<Dependency> dependencies, Map<String, String> extraSlugs) {
    Map<String, String> slugs = new HashMap<>(CURSEFORGE_SLUGS);
    slugs.putAll(extraSlugs);
    return dependencies.stream()
        .map(
            dependency ->
                new Dependency(
                    slugs.getOrDefault(dependency.id(), dependency.id()), dependency.required()))
        .toList();
  }
}
