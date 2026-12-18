package com.grahambartley.shared.gradle;

import com.modrinth.minotaur.ModrinthExtension;
import com.modrinth.minotaur.dependencies.Dependency;
import com.modrinth.minotaur.dependencies.DependencyType;
import com.modrinth.minotaur.dependencies.ModDependency;
import java.util.ArrayList;
import java.util.List;
import net.darkhax.curseforgegradle.TaskPublishCurseForge;
import net.darkhax.curseforgegradle.UploadArtifact;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

final class StoreConventions {

  static final String RELEASE_TYPE_VARIABLE = "MOD_RELEASE_TYPE";
  static final String DRY_RUN_VARIABLE = "MOD_PUBLISH_DRY_RUN";
  static final String DEFAULT_RELEASE_TYPE = "alpha";
  static final String RELEASE_NOTES = "release-notes.md";
  static final String NO_CHANGELOG = "No changelog provided.";

  private StoreConventions() {}

  static void apply(Project project, ModExtension mod) {
    project.getPluginManager().apply("maven-publish");
    project.getPluginManager().apply("com.modrinth.minotaur");

    TaskProvider<AbstractArchiveTask> remapJar =
        project.getTasks().named("remapJar", AbstractArchiveTask.class);
    Provider<String> releaseType =
        project
            .getProviders()
            .environmentVariable(RELEASE_TYPE_VARIABLE)
            .orElse(DEFAULT_RELEASE_TYPE);
    Provider<Boolean> dryRun =
        project
            .getProviders()
            .environmentVariable(DRY_RUN_VARIABLE)
            .map(Boolean::parseBoolean)
            .orElse(false);
    Provider<String> changelog =
        project
            .getProviders()
            .fileContents(project.getLayout().getProjectDirectory().file(RELEASE_NOTES))
            .getAsText()
            .orElse(NO_CHANGELOG);
    Provider<String> displayName =
        project.provider(() -> mod.getName() + " v" + project.getVersion());

    project
        .getExtensions()
        .getByType(PublishingExtension.class)
        .getPublications()
        .register(
            "mavenJava",
            MavenPublication.class,
            publication -> {
              publication.from(project.getComponents().getByName("java"));
              publication.setArtifactId(
                  project
                      .getExtensions()
                      .getByType(BasePluginExtension.class)
                      .getArchivesName()
                      .get());
            });

    ModrinthExtension modrinth = project.getExtensions().getByType(ModrinthExtension.class);
    modrinth.getProjectId().set(mod.getModrinthProject());
    modrinth.getVersionNumber().set(project.provider(() -> project.getVersion().toString()));
    modrinth.getVersionName().set(displayName);
    modrinth.getVersionType().set(releaseType);
    modrinth.getUploadFile().set(remapJar);
    modrinth.getGameVersions().add(mod.getVersions().minecraft());
    modrinth.getLoaders().add("fabric");
    modrinth.getChangelog().set(changelog);
    modrinth.getDebugMode().set(dryRun);
    modrinth
        .getDependencies()
        .addAll(
            mod.getRequiredMods()
                .zip(mod.getOptionalMods(), StoreConventions::modrinthDependencies));

    project
        .getTasks()
        .register(
            "curseforge",
            TaskPublishCurseForge.class,
            task -> {
              task.setGroup("publishing");
              task.setDescription("Uploads the remapped jar to CurseForge.");
              task.dependsOn(remapJar);
              task.apiToken =
                  project.getProviders().environmentVariable("CURSEFORGE_TOKEN").getOrNull();
              task.debugMode = dryRun.get();
              task.doFirst(
                  unused -> {
                    UploadArtifact file =
                        task.upload(
                            curseforgeProject(mod.getCurseforgeProject().getOrElse("")), remapJar);
                    file.displayName = displayName.get();
                    file.releaseType = releaseType.get();
                    file.changelogType = "markdown";
                    file.changelog = changelog.get();
                    file.addGameVersion(mod.getVersions().minecraft());
                    file.addModLoader("Fabric");
                    file.addJavaVersion("Java " + ProjectConventions.JAVA_RELEASE);
                    file.addEnvironment("Client", "Server");
                    file.addRequirement(mod.getRequiredMods().get().toArray());
                    if (!mod.getOptionalMods().get().isEmpty()) {
                      file.addOptional(mod.getOptionalMods().get().toArray());
                    }
                  });
            });
  }

  static List<Dependency> modrinthDependencies(List<String> required, List<String> optional) {
    List<Dependency> dependencies = new ArrayList<>();
    required.forEach(id -> dependencies.add(new ModDependency(id, DependencyType.REQUIRED)));
    optional.forEach(id -> dependencies.add(new ModDependency(id, DependencyType.OPTIONAL)));
    return dependencies;
  }

  static long curseforgeProject(String project) {
    String id = project.strip();
    if (!id.matches("[0-9]+")) {
      throw new GradleException(
          "Set curseforge_project_id in gradle.properties to the numeric CurseForge project ID.");
    }
    return Long.parseLong(id);
  }
}
