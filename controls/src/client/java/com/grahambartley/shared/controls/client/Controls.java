package com.grahambartley.shared.controls.client;

import com.grahambartley.shared.controls.Condition;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;

public final class Controls {

  private static final Map<KeyBinding, Set<Condition>> CONDITIONS = new ConcurrentHashMap<>();

  private Controls() {}

  public static KeyBinding register(final KeyBinding binding, final Condition... conditions) {
    final Set<Condition> declared = Set.copyOf(Arrays.asList(conditions));
    final KeyBinding registered = KeyBindingHelper.registerKeyBinding(binding);
    CONDITIONS.put(registered, declared);
    return registered;
  }

  public static Set<Condition> conditionsOf(final KeyBinding binding) {
    return CONDITIONS.getOrDefault(binding, Set.of());
  }
}
