package com.grahambartley.shared.gradle;

import java.util.List;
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
    mod.getModrinthProject()
        .convention(project.getProviders().gradleProperty("modrinth_project").orElse(modJson.id()));
    mod.getCurseforgeProject()
        .convention(project.getProviders().gradleProperty("curseforge_project_id"));
    mod.getUsesGeckolib().convention(false);
    mod.getRequiredMods().convention(List.of());
    mod.getOptionalMods().convention(List.of());
    mod.getClientOnlyReferences().convention(List.of());
    mod.getNeverBundledPackages().convention(List.of());
    mod.getNeverBundledModIds().convention(List.of());

    ProjectConventions.apply(project, mod);
    LoomConventions.apply(project, mod);
    QualityConventions.apply(project, versions);
    CheckConventions.apply(project, mod);
    StoreConventions.apply(project, mod);
  }
}
