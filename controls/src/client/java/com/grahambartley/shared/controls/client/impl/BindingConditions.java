package com.grahambartley.shared.controls.client.impl;

import com.grahambartley.shared.controls.Condition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.client.option.KeyBinding;

public final class BindingConditions {

  private static final List<Set<Condition>> NONE = List.of(Set.of());

  private static final Map<KeyBinding, List<Set<Condition>>> DECLARED = new ConcurrentHashMap<>();

  private BindingConditions() {}

  public static void declare(final KeyBinding binding, final Set<Condition> conditions) {
    DECLARED.put(binding, List.of(Set.copyOf(conditions)));
  }

  public static void declareAlso(final KeyBinding binding, final Set<Condition> conditions) {
    DECLARED.put(
        binding, Stream.concat(of(binding).stream(), Stream.of(Set.copyOf(conditions))).toList());
  }

  public static List<Set<Condition>> of(final KeyBinding binding) {
    return DECLARED.getOrDefault(binding, NONE);
  }
}
