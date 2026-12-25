package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.Collection;
import java.util.List;

public interface ConfigSpec {

  static Builder builder(final String modId) {
    return DeclaredSpec.builder(modId);
  }

  void register();

  List<? extends Setting<?>> worldSettings();

  String worldFile();

  String clientFile();

  String commandRoot();

  String clientCommandRoot();

  List<String> missingLangKeys(Collection<String> present);

  interface Builder {

    Builder section(String id, Setting<?>... settings);

    Builder clientSection(String id, Setting<?>... settings);

    Builder add(ConfigSection section);

    Builder worldFile(String path);

    Builder clientFile(String path);

    Builder commandRoot(String root, String... aliases);

    Builder commandGroup(String name);

    Builder commandLayout(CommandLayout layout);

    Builder clientCommandRoot(String root);

    Builder clientCommandGroup(String name);

    Builder clientCommandLayout(CommandLayout layout);

    Builder langPrefix(String prefix);

    Builder schemaVersion(int version);

    Builder legacyReader(LegacyReader reader);

    Builder legacyWorldFile(String path, LegacyReader reader);

    Builder legacyClientFile(String path, LegacyReader reader);

    ConfigSpec build();
  }
}
