package com.grahambartley.shared.config.file;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.LegacyReader;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.DeclaredSpec.LegacyFile;
import com.grahambartley.shared.config.value.SettingValues;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ConfigFile {

  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  private final Path file;
  private final List<DeclaredSection> sections;
  private final int schemaVersion;
  private final Optional<LegacyReader> legacyReader;
  private final List<LegacyFile> legacyFiles;
  private final Path legacyBase;
  private final Clock clock;

  public ConfigFile(
      final Path file,
      final List<DeclaredSection> sections,
      final int schemaVersion,
      final Optional<LegacyReader> legacyReader,
      final List<LegacyFile> legacyFiles,
      final Path legacyBase,
      final Clock clock) {
    this.file = file;
    this.sections = List.copyOf(sections);
    this.schemaVersion = schemaVersion;
    this.legacyReader = legacyReader;
    this.legacyFiles = List.copyOf(legacyFiles);
    this.legacyBase = legacyBase;
    this.clock = clock;
  }

  public static ConfigFile world(final DeclaredSpec spec, final Path worldRoot) {
    return new ConfigFile(
        worldRoot.resolve(spec.worldFile()),
        spec.worldSections(),
        spec.schemaVersion(),
        spec.legacyReader(),
        spec.legacyWorldFiles(),
        worldRoot,
        Clock.systemUTC());
  }

  public static ConfigFile client(final DeclaredSpec spec, final Path configDir) {
    return new ConfigFile(
        configDir.resolve(spec.clientFile()),
        spec.clientSections(),
        spec.schemaVersion(),
        spec.legacyReader(),
        spec.legacyClientFiles(),
        configDir,
        Clock.systemUTC());
  }

  public Path path() {
    return file;
  }

  LoadResult load() {
    final List<String> warnings = new ArrayList<>();
    if (!Files.exists(file)) {
      return fromLegacyFiles(warnings);
    }
    final Optional<JsonElement> parsed = parse(file);
    if (parsed.isEmpty() || !parsed.get().isJsonObject()) {
      final String problem = parsed.isEmpty() ? " does not parse" : " is not a JSON object";
      final Optional<Path> broken = keepBroken();
      if (broken.isEmpty()) {
        warnings.add(
            file
                + problem
                + " and could not be moved aside, so the defaults load and it is left as it is");
        return new LoadResult(defaults(), false, true, warnings);
      }
      warnings.add(
          file
              + problem
              + ", so it was kept as "
              + broken.get().getFileName()
              + " and the defaults load");
      return new LoadResult(defaults(), true, false, warnings);
    }
    JsonObject root = parsed.get().getAsJsonObject();
    final Optional<BigDecimal> version = version(root);
    if (version.isPresent() && version.get().compareTo(BigDecimal.valueOf(schemaVersion)) > 0) {
      warnings.add(
          file
              + " has schema version "
              + version.get()
              + ", newer than "
              + schemaVersion
              + ", so the defaults load and the file is left as it is");
      return new LoadResult(defaults(), false, true, warnings);
    }
    boolean converted = false;
    if (older(version) && legacyReader.isPresent()) {
      final Optional<JsonObject> current = legacyReader.get().read(root);
      if (current.isPresent()) {
        root = current.get();
        converted = true;
      }
    }
    final ConfigReader reader = new ConfigReader(sections);
    final SettingValues values = reader.read(root);
    warnings.addAll(reader.warnings());
    final boolean needsWrite = converted || older(version) || reader.changed();
    return new LoadResult(values, needsWrite, false, warnings);
  }

  private boolean older(final Optional<BigDecimal> version) {
    return version
        .map(found -> found.compareTo(BigDecimal.valueOf(schemaVersion)) < 0)
        .orElse(true);
  }

  public void save(final SettingValues values) throws IOException {
    final JsonObject root = new JsonObject();
    root.addProperty(DeclaredSpec.SCHEMA_VERSION_KEY, schemaVersion);
    for (final DeclaredSection section : sections) {
      for (final DeclaredSetting<?> setting : section.settings()) {
        setting.jsonPath().put(root, json(setting, values));
      }
    }
    final Path parent = file.toAbsolutePath().getParent();
    Files.createDirectories(parent);
    final Path temp = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
    try {
      Files.writeString(temp, GSON.toJson(root) + System.lineSeparator(), StandardCharsets.UTF_8);
      move(temp);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  private void move(final Path temp) throws IOException {
    try {
      Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (AtomicMoveNotSupportedException error) {
      Config.LOGGER.warn(
          "{} cannot be replaced atomically here, so it is overwritten in place", file);
      Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static <T> JsonElement json(
      final DeclaredSetting<T> setting, final SettingValues values) {
    return setting.kind().toJson(values.get(setting));
  }

  private LoadResult fromLegacyFiles(final List<String> warnings) {
    for (final LegacyFile legacy : legacyFiles) {
      final Path old = legacyBase.resolve(legacy.path());
      if (!Files.exists(old)) {
        continue;
      }
      final Optional<JsonObject> current =
          parse(old)
              .filter(JsonElement::isJsonObject)
              .flatMap(json -> legacy.reader().read(json.getAsJsonObject()));
      if (current.isPresent()) {
        final ConfigReader reader = new ConfigReader(sections);
        final SettingValues values = reader.read(current.get());
        warnings.add("Read the old settings file " + old);
        warnings.addAll(reader.warnings());
        return new LoadResult(values, true, false, warnings);
      }
      warnings.add("Could not read the old settings file " + old + ", so it was skipped");
    }
    return new LoadResult(defaults(), true, false, warnings);
  }

  private SettingValues defaults() {
    return SettingValues.defaults(
        sections.stream().flatMap(section -> section.settings().stream()).toList());
  }

  private Optional<Path> keepBroken() {
    final String name = file.getFileName().toString();
    final String stem = name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
    Path broken = file.resolveSibling(stem + ".broken." + stamp() + ".json");
    for (int copy = 1; Files.exists(broken); copy++) {
      broken = file.resolveSibling(stem + ".broken." + stamp() + "-" + copy + ".json");
    }
    try {
      Files.move(file, broken);
      return Optional.of(broken);
    } catch (IOException error) {
      return Optional.empty();
    }
  }

  private static Optional<BigDecimal> version(final JsonObject root) {
    final JsonElement version = root.get(DeclaredSpec.SCHEMA_VERSION_KEY);
    if (version == null || !version.isJsonPrimitive() || !version.getAsJsonPrimitive().isNumber()) {
      return Optional.empty();
    }
    return Optional.of(version.getAsBigDecimal());
  }

  private static Optional<JsonElement> parse(final Path path) {
    try {
      return Optional.of(JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)));
    } catch (IOException | RuntimeException error) {
      return Optional.empty();
    }
  }

  private String stamp() {
    return DateTimeFormatter.ISO_INSTANT.format(clock.instant()).replace(":", "-");
  }

  record LoadResult(
      SettingValues values, boolean needsWrite, boolean locked, List<String> warnings) {

    LoadResult {
      warnings = List.copyOf(warnings);
    }
  }
}
