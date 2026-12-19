package com.grahambartley.shared.controls.client.impl;

import com.grahambartley.shared.controls.Condition;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.option.KeyBinding;

public final class BindingConditions {

  private static final Map<KeyBinding, Set<Condition>> DECLARED = new ConcurrentHashMap<>();

  private BindingConditions() {}

  public static void declare(final KeyBinding binding, final Set<Condition> conditions) {
    DECLARED.put(binding, Set.copyOf(conditions));
  }

  public static Set<Condition> of(final KeyBinding binding) {
    return DECLARED.getOrDefault(binding, Set.of());
  }
}
