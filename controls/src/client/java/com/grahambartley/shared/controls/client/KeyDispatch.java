package com.grahambartley.shared.controls.client;

import com.grahambartley.shared.controls.Candidate;
import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.HeldKeys;
import com.grahambartley.shared.controls.KeyChoice;
import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.Specificity;
import com.grahambartley.shared.controls.client.mixin.KeyBindingAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.jetbrains.annotations.Nullable;

public final class KeyDispatch {

  private static final KeyDispatch CLIENT =
      new KeyDispatch(
          ClientSituation::now,
          Controls::conditionsOf,
          () -> KeyBindingAccessor.gbControls$keysById().values(),
          key -> KeyBindingAccessor.gbControls$keyToBindings().get(key));

  private final Supplier<Situation> situation;
  private final Function<KeyBinding, Set<Condition>> conditions;
  private final Supplier<Collection<KeyBinding>> bindings;
  private final Function<InputUtil.Key, KeyBinding> vanillaPicks;
  private final HeldKeys<InputUtil.Key, KeyBinding> held = new HeldKeys<>();

  KeyDispatch(
      final Supplier<Situation> situation,
      final Function<KeyBinding, Set<Condition>> conditions,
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
    final List<Candidate<KeyBinding>> onKey = candidatesOn(boundKey(binding));
    if (onKey.stream().allMatch(candidate -> candidate.conditions().isEmpty())) {
      return true;
    }
    return KeyChoice.winners(onKey, situation.get()).contains(binding);
  }

  public boolean ties(final KeyBinding first, final KeyBinding second) {
    return Specificity.tie(conditions.apply(first), conditions.apply(second));
  }

  public void afterPressedStatesUpdated() {
    final Map<InputUtil.Key, List<KeyBinding>> byKey = new LinkedHashMap<>();
    for (final KeyBinding binding : bindings.get()) {
      final InputUtil.Key key = boundKey(binding);
      if (key.getCategory() == InputUtil.Type.KEYSYM && !InputUtil.UNKNOWN_KEY.equals(key)) {
        byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(binding);
      }
    }
    byKey.forEach(this::settle);
  }

  public void afterUnpressAll() {
    held.clear();
  }

  private void settle(final InputUtil.Key key, final List<KeyBinding> onKey) {
    if (onKey.stream().noneMatch(KeyBinding::isPressed)) {
      held.release(key);
      return;
    }
    final Optional<KeyBinding> holder = held.press(key, () -> choose(key, vanillaPicks.apply(key)));
    for (final KeyBinding binding : onKey) {
      if (binding.isPressed() && holder.filter(chosen -> chosen == binding).isEmpty()) {
        binding.setPressed(false);
      }
    }
  }

  private Optional<KeyBinding> choose(
      final InputUtil.Key key, @Nullable final KeyBinding vanillaPick) {
    return KeyChoice.choose(candidatesOn(key), situation.get(), vanillaPick);
  }

  private List<Candidate<KeyBinding>> candidatesOn(final InputUtil.Key key) {
    return bindings.get().stream()
        .filter(binding -> key.equals(boundKey(binding)))
        .map(binding -> new Candidate<>(binding, conditions.apply(binding)))
        .toList();
  }

  private static InputUtil.Key boundKey(final KeyBinding binding) {
    return InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
  }
}
