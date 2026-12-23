package com.grahambartley.shared.controls.client.impl;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.client.mixin.KeyBindingAccessor;
import com.grahambartley.shared.controls.impl.Candidate;
import com.grahambartley.shared.controls.impl.HeldKeys;
import com.grahambartley.shared.controls.impl.KeyChoice;
import com.grahambartley.shared.controls.impl.Specificity;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.jetbrains.annotations.Nullable;

public final class KeyDispatch {

  private static final KeyDispatch CLIENT =
      new KeyDispatch(
          ClientSituation::now,
          BindingConditions::of,
          () -> KeyBindingAccessor.gbControls$keysById().values(),
          key -> KeyBindingAccessor.gbControls$keyToBindings().get(key));

  private final Supplier<Situation> situation;
  private final Function<KeyBinding, List<Set<Condition>>> conditions;
  private final Supplier<Collection<KeyBinding>> bindings;
  private final Function<InputUtil.Key, KeyBinding> vanillaPicks;
  private final HeldKeys<InputUtil.Key, KeyBinding> held = new HeldKeys<>();

  KeyDispatch(
      final Supplier<Situation> situation,
      final Function<KeyBinding, List<Set<Condition>>> conditions,
      final Supplier<Collection<KeyBinding>> bindings,
      final Function<InputUtil.Key, KeyBinding> vanillaPicks) {
    this.situation = situation;
    this.conditions = conditions;
    this.bindings = bindings;
    this.vanillaPicks = vanillaPicks;
  }

  public static KeyDispatch client() {
    return CLIENT;
  }

  public @Nullable KeyBinding pressTarget(
      final InputUtil.Key key, final boolean pressed, @Nullable final KeyBinding vanillaPick) {
    if (!pressed) {
      return held.release(key).orElse(vanillaPick);
    }
    return held.press(key, () -> choose(key, vanillaPick)).orElse(null);
  }

  public @Nullable KeyBinding countTarget(
      final InputUtil.Key key, @Nullable final KeyBinding vanillaPick) {
    return held.holder(key).or(() -> choose(key, vanillaPick)).orElse(null);
  }

  public boolean allows(final KeyBinding binding) {
    final InputUtil.Key key = boundKey(binding);
    final List<Candidate<KeyBinding>> onKey = candidatesOn(key);
    if (unconditioned(onKey)) {
      return true;
    }
    return countTarget(key, vanillaPicks.apply(key)) == binding;
  }

  public boolean ties(final KeyBinding first, final KeyBinding second) {
    return conditions.apply(first).stream()
        .anyMatch(
            one ->
                conditions.apply(second).stream().anyMatch(other -> Specificity.tie(one, other)));
  }

  public boolean refreshedState(final KeyBinding binding, final boolean keyDown) {
    final InputUtil.Key key = boundKey(binding);
    if (unconditioned(candidatesOn(key))) {
      return keyDown;
    }
    if (!keyDown) {
      held.release(key);
      return false;
    }
    return held.press(key, () -> choose(key, vanillaPicks.apply(key)))
        .filter(holder -> holder == binding)
        .isPresent();
  }

  public void afterUnpressAll() {
    held.clear();
  }

  private Optional<KeyBinding> choose(
      final InputUtil.Key key, @Nullable final KeyBinding vanillaPick) {
    return KeyChoice.choose(candidatesOn(key), situation.get(), vanillaPick);
  }

  private static boolean unconditioned(final List<Candidate<KeyBinding>> onKey) {
    return onKey.stream().allMatch(candidate -> candidate.conditions().isEmpty());
  }

  private List<Candidate<KeyBinding>> candidatesOn(final InputUtil.Key key) {
    return bindings.get().stream()
        .filter(binding -> key.equals(boundKey(binding)))
        .sorted(Comparator.comparing(KeyBinding::getTranslationKey))
        .flatMap(
            binding -> conditions.apply(binding).stream().map(set -> new Candidate<>(binding, set)))
        .toList();
  }

  private static InputUtil.Key boundKey(final KeyBinding binding) {
    return KeyBindingHelper.getBoundKeyOf(binding);
  }
}
