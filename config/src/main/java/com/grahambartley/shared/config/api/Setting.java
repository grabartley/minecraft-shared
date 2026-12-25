package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;

public interface Setting<T> {

  static Setting<Boolean> bool(final String key, final boolean defaultValue) {
    return DeclaredSetting.bool(key, defaultValue);
  }

  static Setting<Integer> integer(
      final String key, final int defaultValue, final int min, final int max) {
    return DeclaredSetting.integer(key, defaultValue, min, max);
  }

  static Setting<Double> decimal(
      final String key,
      final double defaultValue,
      final double min,
      final double max,
      final double step) {
    return DeclaredSetting.decimal(key, defaultValue, min, max, step);
  }

  static <E extends Enum<E>> Setting<E> choice(final String key, final E defaultValue) {
    return DeclaredSetting.choice(key, defaultValue);
  }

  static Setting<String> runtimeChoice(final String key) {
    return DeclaredSetting.runtimeChoice(key);
  }

  static Setting<List<Identifier>> identifierList(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final List<Identifier> defaultValue) {
    return DeclaredSetting.identifierList(key, registry, defaultValue);
  }

  static Setting<List<Identifier>> identifierAllowList(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final List<Identifier> defaultValue) {
    return DeclaredSetting.identifierAllowList(key, registry, defaultValue);
  }

  static Setting<Map<Identifier, Boolean>> identifierFlags(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final Map<Identifier, Boolean> defaultValue) {
    return DeclaredSetting.identifierFlags(key, registry, defaultValue);
  }

  Setting<T> unit(SettingUnit unit);

  Setting<T> restartRequired();

  Setting<T> rule(Predicate<ConfigValues> holds, String reasonKey);

  Setting<T> rule(
      Predicate<ConfigValues> holds, String reasonKey, UnaryOperator<ConfigValues> repair);

  Setting<T> moved(String oldSection, String oldKey);

  Setting<T> hidden();

  Setting<T> onChange(Consumer<T> listener);

  Setting<T> customRow();

  Setting<T> jsonKey(String key);

  Setting<T> langKey(String key);

  String id();

  T defaultValue();
}
