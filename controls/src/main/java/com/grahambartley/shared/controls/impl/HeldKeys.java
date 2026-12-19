package com.grahambartley.shared.controls.impl;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class HeldKeys<K, T> {

  private final Map<K, T> held = new HashMap<>();

  public Optional<T> press(final K key, final Supplier<Optional<T>> chooser) {
    final Optional<T> holder = holder(key);
    if (holder.isPresent()) {
      return holder;
    }
    final Optional<T> chosen = chooser.get();
    chosen.ifPresent(binding -> held.put(key, binding));
    return chosen;
  }

  public Optional<T> holder(final K key) {
    return Optional.ofNullable(held.get(key));
  }

  public Optional<T> release(final K key) {
    return Optional.ofNullable(held.remove(key));
  }

  public void clear() {
    held.clear();
  }
}
