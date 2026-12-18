package com.grahambartley.shared.gradle;

import com.modrinth.minotaur.ModrinthExtension;
import com.modrinth.minotaur.dependencies.Dependency;
import com.modrinth.minotaur.dependencies.DependencyType;
import com.modrinth.minotaur.dependencies.ModDependency;
import java.util.List;
import net.darkhax.curseforgegradle.TaskPublishCurseForge;
import net.darkhax.curseforgegradle.UploadArtifact;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFile;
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
    Provider<List<StoreDependencies.Dependency>> dependencies = dependencies(mod);
    Provider<List<StoreDependencies.Dependency>> curseforgeDependencies =
        curseforgeDependencies(mod);
    Provider<String> curseforgeId = mod.getCurseforgeProject().orElse("");
    Provider<RegularFile> jarFile = remapJar.flatMap(AbstractArchiveTask::getArchiveFile);
    String minecraft = mod.getVersions().minecraft();
    String name = mod.getName();
    Provider<String> displayName = project.provider(() -> name + " v" + project.getVersion());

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
    modrinth.getDependencies().addAll(dependencies.map(StoreConventions::modrinthDependencies));
    project
        .getTasks()
        .named("modrinth")
        .configure(
            task ->
                task.notCompatibleWithConfigurationCache(
                    "Minotaur reads Task.project while it uploads"));

    project
        .getTasks()
        .register(
            "showStoreProjects",
            ShowStoreProjects.class,
            task -> {
              task.setGroup("publishing");
              task.setDescription(
                  "Prints the Modrinth and CurseForge projects the mod uploads to.");
              task.getModrinthProject().set(mod.getModrinthProject());
              task.getCurseforgeProject().set(curseforgeId);
            });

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
                  action -> {
                    UploadArtifact file =
                        ((TaskPublishCurseForge) action)
                            .upload(curseforgeProject(curseforgeId.get()), jarFile);
                    file.displayName = displayName.get();
                    file.releaseType = releaseType.get();
                    file.changelogType = "markdown";
                    file.changelog = changelog.get();
                    file.addGameVersion(minecraft);
                    file.addModLoader("Fabric");
                    file.addJavaVersion("Java " + ProjectConventions.JAVA_RELEASE);
                    file.addEnvironment("Client", "Server");
                    List<String> required =
                        StoreDependencies.ids(curseforgeDependencies.get(), true);
                    List<String> optional =
                        StoreDependencies.ids(curseforgeDependencies.get(), false);
                    file.addRequirement(required.toArray());
                    if (!optional.isEmpty()) {
                      file.addOptional(optional.toArray());
                    }
                  });
            });
  }

  static Provider<List<StoreDependencies.Dependency>> dependencies(ModExtension mod) {
    return mod.getRequiredMods()
        .zip(mod.getOptionalMods(), List::of)
        .zip(
            mod.getUsesGeckolib(),
            (lists, usesGeckolib) ->
                StoreDependencies.of(usesGeckolib, lists.get(0), lists.get(1)));
  }

  static Provider<List<StoreDependencies.Dependency>> curseforgeDependencies(ModExtension mod) {
    return dependencies(mod).zip(mod.getCurseforgeSlugs(), StoreDependencies::onCurseforge);
  }

  private static List<Dependency> modrinthDependencies(
      List<StoreDependencies.Dependency> dependencies) {
    return dependencies.stream()
        .<Dependency>map(
            dependency ->
                new ModDependency(
                    dependency.id(),
                    dependency.required() ? DependencyType.REQUIRED : DependencyType.OPTIONAL))
        .toList();
  }

  static long curseforgeProject(String project) {
    String id = project.strip();
    if (!id.matches("[0-9]+")) {
      throw new GradleException(
          "Set "
              + ModExtension.CURSEFORGE_PROJECT_PROPERTY
              + " in gradle.properties to the numeric CurseForge project ID.");
    }
    return Long.parseLong(id);
  }
}
