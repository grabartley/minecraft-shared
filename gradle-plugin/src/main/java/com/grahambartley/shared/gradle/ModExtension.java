package com.grahambartley.shared.gradle;

import javax.inject.Inject;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;

public abstract class ModExtension {

  static final String NAME = "mod";
  static final String MODRINTH_PROJECT_PROPERTY = "modrinth_project";
  static final String CURSEFORGE_PROJECT_PROPERTY = "curseforge_project_id";

  private final FabricModJson modJson;
  private final SharedVersions versions;

  @Inject
  public ModExtension(FabricModJson modJson, SharedVersions versions) {
    this.modJson = modJson;
    this.versions = versions;
  }

  @Inject
  protected abstract DependencyHandler getDependencyHandler();

  @Inject
  protected abstract ProviderFactory getProviders();

  public String getId() {
    return modJson.id();
  }

  public String getName() {
    return modJson.name();
  }

  public boolean generatesData() {
    return modJson.generatesData();
  }

  public boolean listsGametests() {
    return modJson.listsGametests();
  }

  public SharedVersions getVersions() {
    return versions;
  }

  public Provider<String> getModrinthProject() {
    return getProviders().gradleProperty(MODRINTH_PROJECT_PROPERTY).orElse(getId());
  }

  public Provider<String> getCurseforgeProject() {
    return getProviders().gradleProperty(CURSEFORGE_PROJECT_PROPERTY);
  }

  public abstract Property<Boolean> getUsesGeckolib();

  public abstract ListProperty<String> getRequiredMods();

  public abstract ListProperty<String> getOptionalMods();

  public abstract MapProperty<String, String> getCurseforgeSlugs();

  public abstract ListProperty<String> getClientOnlyReferences();

  public abstract ListProperty<String> getNeverBundledPackages();

  public abstract ListProperty<String> getNeverBundledModIds();

  public void geckolib() {
    getDependencyHandler()
        .add(
            "modImplementation",
            "software.bernie.geckolib:geckolib-fabric-"
                + versions.minecraft()
                + ":"
                + versions.geckolib());
    getUsesGeckolib().set(true);
  }
}
