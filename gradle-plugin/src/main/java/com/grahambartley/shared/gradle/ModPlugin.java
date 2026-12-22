package com.grahambartley.shared.gradle;

import java.util.List;
import java.util.Map;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class ModPlugin implements Plugin<Project> {

  static final String MOD_JSON = "src/main/resources/fabric.mod.json";

  @Override
  public void apply(Project project) {
    FabricModJson modJson = FabricModJson.read(project.file(MOD_JSON).toPath());
    SharedVersions versions = SharedVersions.load();
    ModExtension mod =
        project.getExtensions().create(ModExtension.NAME, ModExtension.class, modJson, versions);
    mod.getUsesGeckolib().convention(false);
    mod.getRequiredMods().convention(List.of());
    mod.getOptionalMods().convention(List.of());
    mod.getCurseforgeSlugs().convention(Map.of());
    mod.getClientOnlyReferences().convention(List.of());
    mod.getNeverBundledPackages().convention(List.of());
    mod.getNeverBundledModIds().convention(List.of());

    ProjectConventions.apply(project, mod);
    LoomConventions.apply(project, mod);
    GametestConventions.apply(project, mod);
    QualityConventions.apply(project, versions);
    CheckConventions.apply(project, mod);
    StoreConventions.apply(project, mod);
  }
}
