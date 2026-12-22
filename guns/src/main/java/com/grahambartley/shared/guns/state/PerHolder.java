package com.grahambartley.shared.guns.state;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;
import net.minecraft.entity.LivingEntity;

public final class PerHolder<K extends LivingEntity, V> {

  private final Map<K, V> values = new MapMaker().weakKeys().makeMap();

  public Optional<V> get(final K holder) {
    return Optional.ofNullable(values.get(holder));
  }

  public void put(final K holder, final V value) {
    values.put(holder, value);
  }

  public V update(final K holder, final V initial, final UnaryOperator<V> next) {
    return values.compute(holder, (key, value) -> next.apply(value == null ? initial : value));
  }

  public Optional<V> remove(final K holder) {
    return Optional.ofNullable(values.remove(holder));
  }

  public void keepIf(final BiPredicate<K, V> kept) {
    values.entrySet().removeIf(entry -> !kept.test(entry.getKey(), entry.getValue()));
  }

  public void advance(final BiFunction<K, V, Optional<V>> next) {
    values.forEach(
        (holder, value) ->
            next.apply(holder, value)
                .ifPresentOrElse(
                    moved -> values.replace(holder, value, moved),
                    () -> values.remove(holder, value)));
  }
}
