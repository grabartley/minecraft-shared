package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.LegacyReader;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class DeclaredSpec implements ConfigSpec {

  static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_.-]*");
  public static final int DEFAULT_SCHEMA_VERSION = 1;
  public static final String SCHEMA_VERSION_KEY = "schemaVersion";
  public static final String EVERY_SETTING = "all";

  private final String modId;
  private final List<DeclaredSection> sections;
  private final Map<String, DeclaredSetting<?>> settings;
  private final String worldFile;
  private final String clientFile;
  private final String commandRoot;
  private final List<String> commandAliases;
  private final Optional<String> commandGroup;
  private final CommandLayout commandLayout;
  private final String clientCommandRoot;
  private final Optional<String> clientCommandGroup;
  private final CommandLayout clientCommandLayout;
  private final String langPrefix;
  private final int schemaVersion;
  private final Optional<LegacyReader> legacyReader;
  private final List<LegacyFile> legacyWorldFiles;
  private final List<LegacyFile> legacyClientFiles;
  private final SettingValues worldDefaults;
  private final SettingValues clientDefaults;

  private DeclaredSpec(final Builder builder) {
    this.modId = builder.modId;
    this.langPrefix = builder.langPrefix != null ? builder.langPrefix : "config." + modId;
    this.worldFile = builder.worldFile != null ? builder.worldFile : modId + "/server-config.json";
    this.clientFile = builder.clientFile != null ? builder.clientFile : modId + "/client.json";
    this.commandRoot = builder.commandRoot != null ? builder.commandRoot : modId;
    this.commandAliases = List.copyOf(builder.commandAliases);
    this.commandGroup = Optional.ofNullable(builder.commandGroup);
    this.commandLayout = builder.commandLayout;
    this.clientCommandRoot =
        builder.clientCommandRoot != null ? builder.clientCommandRoot : commandRoot + "client";
    this.clientCommandGroup = Optional.ofNullable(builder.clientCommandGroup);
    this.clientCommandLayout = builder.clientCommandLayout;
    this.schemaVersion = builder.schemaVersion;
    this.legacyReader = Optional.ofNullable(builder.legacyReader);
    this.legacyWorldFiles = List.copyOf(builder.legacyWorldFiles);
    this.legacyClientFiles = List.copyOf(builder.legacyClientFiles);
    final List<DeclaredSection> ordered = new ArrayList<>();
    builder.sections.stream().filter(DeclaredSection::client).forEach(ordered::add);
    builder.sections.stream().filter(section -> !section.client()).forEach(ordered::add);
    this.sections = List.copyOf(ordered);
    final Map<String, DeclaredSetting<?>> byId = new LinkedHashMap<>();
    for (final DeclaredSection section : sections) {
      section.bind(modId, langPrefix);
      for (final DeclaredSetting<?> setting : section.settings()) {
        byId.put(setting.id(), setting);
      }
    }
    this.settings = byId;
    this.worldDefaults = SettingValues.defaults(worldSettings());
    this.clientDefaults = SettingValues.defaults(clientSettings());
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
    final Set<String> known = Set.copyOf(present);
    return requiredLangKeys().stream().filter(key -> !known.contains(key)).toList();
  }

  private Set<String> requiredLangKeys() {
    final Set<String> keys = new LinkedHashSet<>();
    keys.add(titleKey());
    for (final DeclaredSection section : sections) {
      keys.add(section.titleKey());
      keys.add(section.descriptionKey());
      for (final DeclaredSetting<?> setting : section.settings()) {
        keys.add(setting.langStem());
        keys.add(setting.descriptionKey());
        if (setting.kind() instanceof ChoiceKind<?> choice) {
          choice.values().forEach(value -> keys.add(ChoiceKind.langKey(setting.langStem(), value)));
        }
        if (setting.kind() instanceof RuntimeChoiceKind) {
          keys.add(RuntimeChoiceKind.unsetLangKey(setting.langStem()));
        }
      }
    }
    return keys;
  }

  public String modId() {
    return modId;
  }

  public List<DeclaredSection> sections() {
    return sections;
  }

  public List<DeclaredSection> worldSections() {
    return sections.stream().filter(section -> !section.client()).toList();
  }

  public List<DeclaredSection> clientSections() {
    return sections.stream().filter(DeclaredSection::client).toList();
  }

  public List<DeclaredSetting<?>> settings() {
    return List.copyOf(settings.values());
  }

  @Override
  public List<DeclaredSetting<?>> worldSettings() {
    return settings.values().stream().filter(setting -> !setting.client()).toList();
  }

  public List<DeclaredSetting<?>> clientSettings() {
    return settings.values().stream().filter(DeclaredSetting::client).toList();
  }

  public SettingValues worldDefaults() {
    return worldDefaults;
  }

  public SettingValues clientDefaults() {
    return clientDefaults;
  }

  public Optional<DeclaredSetting<?>> setting(final String id) {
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

  public Optional<String> commandGroup() {
    return commandGroup;
  }

  public CommandLayout commandLayout() {
    return commandLayout;
  }

  @Override
  public String clientCommandRoot() {
    return clientCommandRoot;
  }

  public Optional<String> clientCommandGroup() {
    return clientCommandGroup;
  }

  public CommandLayout clientCommandLayout() {
    return clientCommandLayout;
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

  public static final class Builder implements ConfigSpec.Builder {

    private final String modId;
    private final List<DeclaredSection> sections = new ArrayList<>();
    private final List<String> commandAliases = new ArrayList<>();
    private final List<LegacyFile> legacyWorldFiles = new ArrayList<>();
    private final List<LegacyFile> legacyClientFiles = new ArrayList<>();
    private String worldFile;
    private String clientFile;
    private String commandRoot;
    private String commandGroup;
    private CommandLayout commandLayout = CommandLayout.SECTIONS;
    private String clientCommandRoot;
    private String clientCommandGroup;
    private CommandLayout clientCommandLayout = CommandLayout.SECTIONS;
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
    public Builder section(final String id, final Setting<?>... settings) {
      return add(DeclaredSection.world(id, settings));
    }

    @Override
    public Builder clientSection(final String id, final Setting<?>... settings) {
      return add(DeclaredSection.client(id, settings));
    }

    @Override
    public Builder add(final ConfigSection section) {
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
    public Builder commandGroup(final String name) {
      this.commandGroup = group(name);
      return this;
    }

    private static String group(final String name) {
      if (!DeclaredSection.ID.matcher(name).matches()) {
        throw new IllegalArgumentException(
            "Command group '" + name + "' must match " + DeclaredSection.ID);
      }
      return name;
    }

    @Override
    public Builder commandLayout(final CommandLayout layout) {
      this.commandLayout = Objects.requireNonNull(layout, "layout");
      return this;
    }

    @Override
    public Builder clientCommandRoot(final String root) {
      this.clientCommandRoot = root;
      return this;
    }

    @Override
    public Builder clientCommandGroup(final String name) {
      this.clientCommandGroup = group(name);
      return this;
    }

    @Override
    public Builder clientCommandLayout(final CommandLayout layout) {
      this.clientCommandLayout = Objects.requireNonNull(layout, "layout");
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
    public DeclaredSpec build() {
      check();
      return new DeclaredSpec(this);
    }

    private void check() {
      final Set<String> ids = new HashSet<>();
      final List<JsonPath> worldPaths = new ArrayList<>();
      final List<JsonPath> clientPaths = new ArrayList<>();
      for (final DeclaredSection section : sections) {
        if (!ids.add(section.id())) {
          throw new IllegalArgumentException("Section '" + section.id() + "' is declared twice");
        }
        for (final DeclaredSetting<?> setting : section.settings()) {
          claim(
              section.client() ? clientPaths : worldPaths,
              JsonPath.of(section.jsonKey(), setting.jsonKey()));
        }
        checkCommandWords(List.of(section), List.of());
      }
      for (final DeclaredSection section : sections) {
        for (final DeclaredSetting<?> setting : section.settings()) {
          setting
              .movedFrom()
              .ifPresent(moved -> claim(section.client() ? clientPaths : worldPaths, moved.path()));
        }
      }
      checkCommandWords(commandLayout, false);
      checkCommandWords(clientCommandLayout, true);
      if (sections.isEmpty()) {
        throw new IllegalArgumentException("A config spec needs at least one section");
      }
    }

    private void checkCommandWords(final CommandLayout layout, final boolean client) {
      final List<DeclaredSection> tree =
          sections.stream().filter(section -> section.client() == client).toList();
      switch (layout) {
        case SECTIONS -> {}
        case VERBS -> checkCommandWords(tree, List.of(EVERY_SETTING));
        case KEYS -> checkCommandWords(tree, DeclaredSection.RESERVED);
      }
    }

    private static void checkCommandWords(
        final List<DeclaredSection> sections, final Collection<String> kept) {
      final Map<JsonPath, String> taken = new LinkedHashMap<>();
      kept.forEach(word -> taken.put(new JsonPath(List.of(word)), word));
      for (final DeclaredSection section : sections) {
        for (final DeclaredSetting<?> setting : section.settings()) {
          final JsonPath words = new JsonPath(setting.words());
          final String id = section.id() + "." + setting.key();
          taken.forEach(
              (other, otherId) -> {
                if (other.overlaps(words)) {
                  throw new IllegalArgumentException(
                      "Commands cannot tell setting '" + id + "' from '" + otherId + "'");
                }
              });
          taken.put(words, id);
        }
      }
    }

    private static void claim(final List<JsonPath> taken, final JsonPath path) {
      if (path.toString().equals(SCHEMA_VERSION_KEY)) {
        throw new IllegalArgumentException("JSON path '" + path + "' is kept for the file version");
      }
      for (final JsonPath other : taken) {
        if (other.overlaps(path)) {
          throw new IllegalArgumentException(
              "JSON paths '" + other + "' and '" + path + "' overlap in one file");
        }
      }
      taken.add(path);
    }
  }

  public record LegacyFile(String path, LegacyReader reader) {}
}
