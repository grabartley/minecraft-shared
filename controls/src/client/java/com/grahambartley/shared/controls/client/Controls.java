package com.grahambartley.shared.controls.client;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.client.impl.BindingConditions;
import com.grahambartley.shared.controls.client.impl.ClientSituation;
import java.util.Arrays;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;

public final class Controls {

  private Controls() {}

  public static KeyBinding register(final KeyBinding binding, final Condition... conditions) {
    final Set<Condition> declared = setOf(conditions);
    final KeyBinding registered = KeyBindingHelper.registerKeyBinding(binding);
    BindingConditions.declare(registered, declared);
    return registered;
  }

  public static void alsoWhen(final KeyBinding binding, final Condition... conditions) {
    BindingConditions.declareAlso(binding, setOf(conditions));
  }

  public static Situation situation() {
    return ClientSituation.now();
  }

  private static Set<Condition> setOf(final Condition... conditions) {
    return Set.copyOf(Arrays.asList(conditions));
  }
}
