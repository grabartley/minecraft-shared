package com.grahambartley.shared.config.spec;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class ConfigSection implements com.grahambartley.shared.config.api.ConfigSection {

  static final Pattern ID = Pattern.compile("[a-z][a-z0-9_]*");
  static final Set<String> RESERVED = Set.of("status", "reset", "help");

  private final String id;
  private final boolean client;
  private final List<Setting<?>> settings;
  private String jsonKey;
  private String langKey;
  private String langStem;
  private String modId;

  private ConfigSection(final String id, final boolean client, final List<Setting<?>> settings) {
    if (!ID.matcher(id).matches() || RESERVED.contains(id)) {
      throw new IllegalArgumentException(
          "Section id '" + id + "' must match " + ID + " and not be one of " + RESERVED);
    }
    this.id = id;
    this.client = client;
    this.settings = List.copyOf(settings);
    this.jsonKey = id;
  }

  public static ConfigSection world(
      final String id, final com.grahambartley.shared.config.api.Setting<?>... settings) {
    return new ConfigSection(id, false, declared(settings));
  }

  public static ConfigSection client(
      final String id, final com.grahambartley.shared.config.api.Setting<?>... settings) {
    return new ConfigSection(id, true, declared(settings));
  }

  private static List<Setting<?>> declared(
      final com.grahambartley.shared.config.api.Setting<?>... settings) {
    return Arrays.stream(settings).<Setting<?>>map(Declared::setting).toList();
  }

  @Override
  public ConfigSection jsonKey(final String value) {
    open();
    if (!JsonPath.SECTION_KEY.matcher(value).matches()) {
      throw new IllegalArgumentException(
          "Section JSON key '" + value + "' must be empty or dot separated keys");
    }
    this.jsonKey = value;
    return this;
  }

  @Override
  public ConfigSection langKey(final String value) {
    open();
    this.langKey = value;
    return this;
  }

  void bind(final String specModId, final String specLangPrefix) {
    open();
    this.modId = specModId;
    this.langStem = langKey != null ? langKey : specLangPrefix + "." + id;
    settings.forEach(setting -> setting.bind(this));
  }

  private void open() {
    if (langStem != null) {
      throw new IllegalStateException("Section '" + id + "' already belongs to a spec");
    }
  }

  public String id() {
    return id;
  }

  public String modId() {
    return modId;
  }

  public boolean client() {
    return client;
  }

  public List<Setting<?>> settings() {
    return settings;
  }

  public String jsonKey() {
    return jsonKey;
  }

  public String langStem() {
    return langStem;
  }

  public String titleKey() {
    return langStem + ".title";
  }

  public String descriptionKey() {
    return langStem + ".description";
  }
}
