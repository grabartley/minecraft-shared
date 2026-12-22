package com.grahambartley.shared.gradle;

import net.fabricmc.loom.api.LoomGradleExtensionAPI;
import org.gradle.api.Project;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;

final class GametestConventions {

  static final String SOURCE_SET = "gametest";
  static final String FOLDER = "src/gametest";
  static final String MOD_JSON = FOLDER + "/resources/fabric.mod.json";

  private GametestConventions() {}

  static void apply(Project project, ModExtension mod) {
    if (mod.listsGametests()) {
      throw new IllegalStateException(
          ModPlugin.MOD_JSON
              + " lists gametests, so players would download them. Move them to "
              + FOLDER
              + " and list them in "
              + MOD_JSON);
    }
    if (!project.file(FOLDER).isDirectory()) {
      return;
    }
    FabricModJson gametests = FabricModJson.read(project.file(MOD_JSON).toPath());
    if (gametests.id().equals(mod.getId())) {
      throw new IllegalStateException(
          MOD_JSON + " needs an id of its own, such as " + mod.getId() + "_gametest");
    }

    SourceSetContainer sourceSets = project.getExtensions().getByType(SourceSetContainer.class);
    SourceSet main = sourceSets.getByName(SourceSet.MAIN_SOURCE_SET_NAME);
    SourceSet gametest = sourceSets.create(SOURCE_SET);
    gametest.setCompileClasspath(
        gametest.getCompileClasspath().plus(main.getCompileClasspath()).plus(main.getOutput()));
    gametest.setRuntimeClasspath(
        gametest.getRuntimeClasspath().plus(main.getRuntimeClasspath()).plus(main.getOutput()));

    SourceSet test = sourceSets.getByName(SourceSet.TEST_SOURCE_SET_NAME);
    test.setCompileClasspath(test.getCompileClasspath().plus(gametest.getOutput()));
    test.setRuntimeClasspath(test.getRuntimeClasspath().plus(gametest.getOutput()));

    LoomGradleExtensionAPI loom = project.getExtensions().getByType(LoomGradleExtensionAPI.class);
    loom.createRemapConfigurations(gametest);
    loom.getMods().register(gametests.id(), settings -> settings.sourceSet(gametest));
    for (String run : new String[] {"gametest", "gametestServer"}) {
      loom.getRuns().named(run).configure(settings -> settings.source(gametest));
    }
    LoomConventions.expandModJson(
        project, gametest.getProcessResourcesTaskName(), mod.getVersions());
  }
}
