package com.grahambartley.shared.gradle;

import javax.inject.Inject;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

public abstract class ModExtension {

  static final String NAME = "mod";

  private final FabricModJson modJson;
  private final SharedVersions versions;

  @Inject
  public ModExtension(FabricModJson modJson, SharedVersions versions) {
    this.modJson = modJson;
    this.versions = versions;
  }

  @Inject
  protected abstract DependencyHandler getDependencyHandler();

  public String getId() {
    return modJson.id();
  }

  public String getName() {
    return modJson.name();
  }

  public boolean generatesData() {
    return modJson.generatesData();
  }

  public SharedVersions getVersions() {
    return versions;
  }

  public abstract Property<String> getModrinthProject();

  public abstract Property<String> getCurseforgeProject();

  public abstract Property<Boolean> getUsesGeckolib();

  public abstract ListProperty<String> getRequiredMods();

  public abstract ListProperty<String> getOptionalMods();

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
