package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class DeclaredSetting<T> implements Setting<T> {

  static final Pattern KEY = Pattern.compile("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)*");

  private final String key;
  private final SettingKind<T> kind;
  private final T defaultValue;
  private final List<Rule> rules = new ArrayList<>();
  private final List<Consumer<T>> listeners = new ArrayList<>();
  private final List<BiConsumer<MinecraftServer, T>> worldListeners = new CopyOnWriteArrayList<>();
  private SettingUnit unit = SettingUnit.NONE;
  private boolean restartRequired;
  private boolean hidden;
  private boolean customRow;
  private MovedFrom moved;
  private String jsonKey;
  private String langKey;
  private DeclaredSection section;
  private String langStem;

  private DeclaredSetting(final String key, final SettingKind<T> kind, final T defaultValue) {
    if (!KEY.matcher(key).matches()) {
      throw new IllegalArgumentException("Setting key '" + key + "' must match " + KEY);
    }
    this.key = key;
    this.kind = kind;
    kind.problem(defaultValue, SettingUnit.NONE)
        .ifPresent(
            problem -> {
              throw new IllegalArgumentException("Default of '" + key + "' is invalid");
            });
    this.defaultValue = kind.normalise(defaultValue);
    this.jsonKey = key;
  }

  public static DeclaredSetting<Boolean> bool(final String key, final boolean defaultValue) {
    return new DeclaredSetting<>(key, new BoolKind(), defaultValue);
  }

  public static DeclaredSetting<Integer> integer(
      final String key, final int defaultValue, final int min, final int max) {
    return new DeclaredSetting<>(key, new IntegerKind(min, max), defaultValue);
  }

  public static DeclaredSetting<Double> decimal(
      final String key,
      final double defaultValue,
      final double min,
      final double max,
      final double step) {
    return new DeclaredSetting<>(key, new DecimalKind(min, max, step), defaultValue);
  }

  public static <E extends Enum<E>> DeclaredSetting<E> choice(
      final String key, final E defaultValue) {
    return new DeclaredSetting<>(
        key, new ChoiceKind<>(defaultValue.getDeclaringClass()), defaultValue);
  }

  public static DeclaredSetting<String> runtimeChoice(final String key) {
    return new DeclaredSetting<>(key, new RuntimeChoiceKind(), RuntimeChoiceKind.UNSET);
  }

  public static DeclaredSetting<List<Identifier>> identifierList(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final List<Identifier> defaultValue) {
    return new DeclaredSetting<>(
        key, new IdentifierListKind(registry, WhenEmpty.HOLDS_NONE), defaultValue);
  }

  public static DeclaredSetting<List<Identifier>> identifierAllowList(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final List<Identifier> defaultValue) {
    return new DeclaredSetting<>(
        key, new IdentifierListKind(registry, WhenEmpty.ALLOWS_ALL), defaultValue);
  }

  public static DeclaredSetting<Map<Identifier, Boolean>> identifierFlags(
      final String key,
      final RegistryKey<? extends Registry<?>> registry,
      final Map<Identifier, Boolean> defaultValue) {
    return new DeclaredSetting<>(key, new IdentifierFlagsKind(registry), defaultValue);
  }

  @Override
  public DeclaredSetting<T> unit(final SettingUnit value) {
    open();
    this.unit = value;
    return this;
  }

  @Override
  public DeclaredSetting<T> restartRequired() {
    open();
    this.restartRequired = true;
    return this;
  }

  @Override
  public DeclaredSetting<T> rule(final Predicate<ConfigValues> holds, final String reasonKey) {
    return rule(new Rule(holds, reasonKey, Optional.empty()));
  }

  @Override
  public DeclaredSetting<T> rule(
      final Predicate<ConfigValues> holds,
      final String reasonKey,
      final UnaryOperator<ConfigValues> repair) {
    return rule(new Rule(holds, reasonKey, Optional.of(repair)));
  }

  private DeclaredSetting<T> rule(final Rule rule) {
    open();
    this.rules.add(rule);
    return this;
  }

  @Override
  public DeclaredSetting<T> moved(final String oldSection, final String oldKey) {
    open();
    if (!JsonPath.SECTION_KEY.matcher(oldSection).matches()
        || !JsonPath.KEY.matcher(oldKey).matches()) {
      throw new IllegalArgumentException(
          "Old place '" + oldSection + "." + oldKey + "' of '" + key + "' is not a JSON path");
    }
    this.moved = new MovedFrom(oldSection, oldKey);
    return this;
  }

  @Override
  public DeclaredSetting<T> hidden() {
    open();
    this.hidden = true;
    return this;
  }

  @Override
  public DeclaredSetting<T> onChange(final Consumer<T> listener) {
    open();
    this.listeners.add(listener);
    return this;
  }

  @Override
  public DeclaredSetting<T> customRow() {
    open();
    this.customRow = true;
    return this;
  }

  @Override
  public DeclaredSetting<T> jsonKey(final String value) {
    open();
    if (!JsonPath.KEY.matcher(value).matches()) {
      throw new IllegalArgumentException(
          "Setting JSON key '" + value + "' must be dot separated keys");
    }
    this.jsonKey = value;
    return this;
  }

  @Override
  public DeclaredSetting<T> langKey(final String value) {
    open();
    this.langKey = value;
    return this;
  }

  void bind(final DeclaredSection owner) {
    open();
    this.section = owner;
    this.langStem = langKey != null ? langKey : owner.langStem() + "." + key;
  }

  private void open() {
    if (section != null) {
      throw new IllegalStateException("Setting '" + id() + "' already belongs to a spec");
    }
  }

  @Override
  public String id() {
    return section == null ? key : section.id() + "." + key;
  }

  public String key() {
    return key;
  }

  public List<String> words() {
    return List.of(key.split("\\."));
  }

  public DeclaredSection section() {
    return section;
  }

  public boolean client() {
    return section.client();
  }

  public SettingKind<T> kind() {
    return kind;
  }

  @Override
  public T defaultValue() {
    return defaultValue;
  }

  public SettingUnit unit() {
    return unit;
  }

  public boolean needsRestart() {
    return restartRequired;
  }

  public boolean isHidden() {
    return hidden;
  }

  public boolean usesCustomRow() {
    return customRow;
  }

  public Optional<MovedFrom> movedFrom() {
    return Optional.ofNullable(moved);
  }

  public List<Rule> rules() {
    return List.copyOf(rules);
  }

  public String jsonKey() {
    return jsonKey;
  }

  public JsonPath jsonPath() {
    return JsonPath.of(section().jsonKey(), jsonKey);
  }

  public String langStem() {
    return langStem;
  }

  public String descriptionKey() {
    return langStem + ".description";
  }

  public Text label() {
    return Text.translatable(langStem);
  }

  public Text description() {
    return Text.translatable(descriptionKey());
  }

  public Text hint() {
    return kind.hint(defaultValue, unit, langStem);
  }

  public Text shown(final T value) {
    return kind.shown(value, unit, langStem);
  }

  public Optional<Text> problem(final T value) {
    return kind.problem(value, unit);
  }

  @SuppressWarnings("unchecked")
  public T cast(final Object value) {
    return (T) value;
  }

  public void onWorldChange(final BiConsumer<MinecraftServer, T> listener) {
    worldListeners.add(listener);
  }

  public void changed(final Object value) {
    final T typed = cast(value);
    listeners.forEach(listener -> tell(() -> listener.accept(typed)));
  }

  public void changed(final MinecraftServer server, final Object value) {
    final T typed = cast(value);
    worldListeners.forEach(listener -> tell(() -> listener.accept(server, typed)));
  }

  private void tell(final Runnable listener) {
    try {
      listener.run();
    } catch (RuntimeException error) {
      Config.LOGGER.error("A change listener of '{}' failed", id(), error);
    }
  }

  @Override
  public String toString() {
    return id();
  }

  public record Rule(
      Predicate<ConfigValues> holds,
      String reasonKey,
      Optional<UnaryOperator<ConfigValues>> repair) {}

  public record MovedFrom(String section, String key) {

    public JsonPath path() {
      return JsonPath.of(section, key);
    }
  }
}
