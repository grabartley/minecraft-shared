package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.api.LegacyReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class ConfigSpec implements com.grahambartley.shared.config.api.ConfigSpec {

  static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_.-]*");
  public static final int DEFAULT_SCHEMA_VERSION = 1;
  public static final String SCHEMA_VERSION_KEY = "schemaVersion";

  private final String modId;
  private final List<ConfigSection> sections;
  private final Map<String, Setting<?>> settings;
  private final String worldFile;
  private final String clientFile;
  private final String commandRoot;
  private final List<String> commandAliases;
  private final String clientCommandRoot;
  private final String langPrefix;
  private final int schemaVersion;
  private final Optional<LegacyReader> legacyReader;
  private final List<LegacyFile> legacyWorldFiles;
  private final List<LegacyFile> legacyClientFiles;

  private ConfigSpec(final Builder builder) {
    this.modId = builder.modId;
    this.langPrefix = builder.langPrefix != null ? builder.langPrefix : "config." + modId;
    this.worldFile = builder.worldFile != null ? builder.worldFile : modId + "/server-config.json";
    this.clientFile = builder.clientFile != null ? builder.clientFile : modId + "/client.json";
    this.commandRoot = builder.commandRoot != null ? builder.commandRoot : modId;
    this.commandAliases = List.copyOf(builder.commandAliases);
    this.clientCommandRoot =
        builder.clientCommandRoot != null ? builder.clientCommandRoot : commandRoot + "client";
    this.schemaVersion = builder.schemaVersion;
    this.legacyReader = Optional.ofNullable(builder.legacyReader);
    this.legacyWorldFiles = List.copyOf(builder.legacyWorldFiles);
    this.legacyClientFiles = List.copyOf(builder.legacyClientFiles);
    final List<ConfigSection> ordered = new ArrayList<>();
    builder.sections.stream().filter(ConfigSection::client).forEach(ordered::add);
    builder.sections.stream().filter(section -> !section.client()).forEach(ordered::add);
    this.sections = List.copyOf(ordered);
    final Map<String, Setting<?>> byId = new LinkedHashMap<>();
    for (final ConfigSection section : sections) {
      section.bind(modId, langPrefix);
      for (final Setting<?> setting : section.settings()) {
        byId.put(setting.id(), setting);
      }
    }
    this.settings = byId;
  }

  public static Builder builder(final String modId) {
    return new Builder(modId);
  }

  @Override
  public void register() {
    ConfigRegistry.register(this);
  }

  @Override
  public List<String> missingLangKeys(final Collection<String> present) {
    return ConfigLangCheck.missing(this, present);
  }

  public String modId() {
    return modId;
  }

  public List<ConfigSection> sections() {
    return sections;
  }

  public List<ConfigSection> worldSections() {
    return sections.stream().filter(section -> !section.client()).toList();
  }

  public List<ConfigSection> clientSections() {
    return sections.stream().filter(ConfigSection::client).toList();
  }

  public List<Setting<?>> settings() {
    return List.copyOf(settings.values());
  }

  public List<Setting<?>> worldSettings() {
    return settings.values().stream().filter(setting -> !setting.client()).toList();
  }

  public List<Setting<?>> clientSettings() {
    return settings.values().stream().filter(Setting::client).toList();
  }

  public Optional<Setting<?>> setting(final String id) {
    return Optional.ofNullable(settings.get(id));
  }

  @Override
  public String worldFile() {
    return worldFile;
  }

  @Override
  public String clientFile() {
    return clientFile;
  }

  @Override
  public String commandRoot() {
    return commandRoot;
  }

  public List<String> commandAliases() {
    return commandAliases;
  }

  @Override
  public String clientCommandRoot() {
    return clientCommandRoot;
  }

  public String langPrefix() {
    return langPrefix;
  }

  public String titleKey() {
    return langPrefix + ".title";
  }

  public int schemaVersion() {
    return schemaVersion;
  }

  public Optional<LegacyReader> legacyReader() {
    return legacyReader;
  }

  public List<LegacyFile> legacyWorldFiles() {
    return legacyWorldFiles;
  }

  public List<LegacyFile> legacyClientFiles() {
    return legacyClientFiles;
  }

  public static final class Builder
      implements com.grahambartley.shared.config.api.ConfigSpec.Builder {

    private final String modId;
    private final List<ConfigSection> sections = new ArrayList<>();
    private final List<String> commandAliases = new ArrayList<>();
    private final List<LegacyFile> legacyWorldFiles = new ArrayList<>();
    private final List<LegacyFile> legacyClientFiles = new ArrayList<>();
    private String worldFile;
    private String clientFile;
    private String commandRoot;
    private String clientCommandRoot;
    private String langPrefix;
    private int schemaVersion = DEFAULT_SCHEMA_VERSION;
    private LegacyReader legacyReader;

    private Builder(final String modId) {
      if (!MOD_ID.matcher(modId).matches()) {
        throw new IllegalArgumentException("Mod id '" + modId + "' must match " + MOD_ID);
      }
      this.modId = modId;
    }

    @Override
    public Builder section(
        final String id, final com.grahambartley.shared.config.api.Setting<?>... settings) {
      return add(ConfigSection.world(id, settings));
    }

    @Override
    public Builder clientSection(
        final String id, final com.grahambartley.shared.config.api.Setting<?>... settings) {
      return add(ConfigSection.client(id, settings));
    }

    @Override
    public Builder add(final com.grahambartley.shared.config.api.ConfigSection section) {
      sections.add(Declared.section(section));
      return this;
    }

    @Override
    public Builder worldFile(final String path) {
      this.worldFile = path;
      return this;
    }

    @Override
    public Builder clientFile(final String path) {
      this.clientFile = path;
      return this;
    }

    @Override
    public Builder commandRoot(final String root, final String... aliases) {
      this.commandRoot = root;
      this.commandAliases.addAll(List.of(aliases));
      return this;
    }

    @Override
    public Builder clientCommandRoot(final String root) {
      this.clientCommandRoot = root;
      return this;
    }

    @Override
    public Builder langPrefix(final String prefix) {
      this.langPrefix = prefix;
      return this;
    }

    @Override
    public Builder schemaVersion(final int version) {
      if (version < 1) {
        throw new IllegalArgumentException("Schema version must be 1 or more, was " + version);
      }
      this.schemaVersion = version;
      return this;
    }

    @Override
    public Builder legacyReader(final LegacyReader reader) {
      this.legacyReader = reader;
      return this;
    }

    @Override
    public Builder legacyWorldFile(final String path, final LegacyReader reader) {
      legacyWorldFiles.add(new LegacyFile(path, reader));
      return this;
    }

    @Override
    public Builder legacyClientFile(final String path, final LegacyReader reader) {
      legacyClientFiles.add(new LegacyFile(path, reader));
      return this;
    }

    @Override
    public ConfigSpec build() {
      check();
      return new ConfigSpec(this);
    }

    private void check() {
      final Set<String> ids = new HashSet<>();
      final List<JsonPath> worldPaths = new ArrayList<>();
      final List<JsonPath> clientPaths = new ArrayList<>();
      for (final ConfigSection section : sections) {
        if (!ids.add(section.id())) {
          throw new IllegalArgumentException("Section '" + section.id() + "' is declared twice");
        }
        final Set<String> keys = new HashSet<>();
        for (final Setting<?> setting : section.settings()) {
          if (!keys.add(setting.key())) {
            throw new IllegalArgumentException(
                "Setting '" + setting.key() + "' is declared twice in '" + section.id() + "'");
          }
          claim(
              section.client() ? clientPaths : worldPaths,
              JsonPath.of(section.jsonKey(), setting.jsonKey()));
        }
      }
      for (final ConfigSection section : sections) {
        for (final Setting<?> setting : section.settings()) {
          setting
              .movedFrom()
              .ifPresent(moved -> claim(section.client() ? clientPaths : worldPaths, moved.path()));
        }
      }
      if (sections.isEmpty()) {
        throw new IllegalArgumentException("A config spec needs at least one section");
      }
    }

    private static void claim(final List<JsonPath> taken, final JsonPath path) {
      if (path.toString().equals(SCHEMA_VERSION_KEY)) {
        throw new IllegalArgumentException("JSON path '" + path + "' is kept for the file version");
      }
      for (final JsonPath other : taken) {
        if (other.equals(path) || other.within(path) || path.within(other)) {
          throw new IllegalArgumentException(
              "JSON paths '" + other + "' and '" + path + "' overlap in one file");
        }
      }
      taken.add(path);
    }
  }
}
