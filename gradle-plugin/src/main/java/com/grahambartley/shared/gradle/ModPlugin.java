package com.grahambartley.shared.gradle;

import java.util.List;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class ModPlugin implements Plugin<Project> {

  static final String MOD_JSON = "src/main/resources/fabric.mod.json";

  static final List<String> REQUIRED_MODS = List.of("fabric-api");
  static final List<String> CLIENT_ONLY_REFERENCES = List.of("net.minecraft.client.");
  static final List<String> NEVER_BUNDLED_PACKAGES =
      List.of(
          "com/terraformersmc/modmenu/",
          "mezz/jei/",
          "dev/emi/",
          "me/shedaniel/rei/",
          "software/bernie/geckolib/");
  static final List<String> NEVER_BUNDLED_MOD_IDS =
      List.of("modmenu", "jei", "emi", "roughlyenoughitems", ModExtension.GECKOLIB_STORE_ID);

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
    mod.getRequiredMods().set(REQUIRED_MODS);
    mod.getOptionalMods().set(List.of());
    mod.getClientOnlyReferences().set(CLIENT_ONLY_REFERENCES);
    mod.getNeverBundledPackages().set(NEVER_BUNDLED_PACKAGES);
    mod.getNeverBundledModIds().set(NEVER_BUNDLED_MOD_IDS);

    ProjectConventions.apply(project, mod);
    LoomConventions.apply(project, mod);
    QualityConventions.apply(project, versions);
    CheckConventions.apply(project, mod);
    StoreConventions.apply(project, mod);
  }
}
