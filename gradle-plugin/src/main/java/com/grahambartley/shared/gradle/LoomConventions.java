package com.grahambartley.shared.gradle;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.loom.api.LoomGradleExtensionAPI;
import net.fabricmc.loom.api.fabricapi.FabricApiExtension;
import net.fabricmc.loom.configuration.ide.RunConfigSettings;
import org.gradle.api.Project;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.testing.Test;
import org.gradle.language.jvm.tasks.ProcessResources;

final class LoomConventions {

  static final String GAMETEST_REPORT = "gametest-results.xml";
  static final String GAMETEST_DIR = "build/gametest";
  static final String SERVER_SMOKE_DIR = "build/server-smoke";
  static final Duration GAMETEST_TIMEOUT = Duration.ofMinutes(15);
  static final String TEST_SUPPORT = "com.grahambartley.shared:test-support:";
  static final String EXTENSION_AUTODETECTION = "junit.jupiter.extensions.autodetection.enabled";

  private LoomConventions() {}

  static void apply(Project project, ModExtension mod) {
    project.getPluginManager().apply("fabric-loom");
    LoomGradleExtensionAPI loom = project.getExtensions().getByType(LoomGradleExtensionAPI.class);
    loom.splitEnvironmentSourceSets();

    SourceSetContainer sourceSets = project.getExtensions().getByType(SourceSetContainer.class);
    SourceSet main = sourceSets.getByName(SourceSet.MAIN_SOURCE_SET_NAME);
    SourceSet client = sourceSets.getByName("client");
    loom.getMods()
        .register(
            mod.getId(),
            settings -> {
              settings.sourceSet(main);
              settings.sourceSet(client);
            });

    File accessWidener = project.file("src/main/resources/" + mod.getId() + ".accesswidener");
    if (accessWidener.isFile()) {
      loom.getAccessWidenerPath().set(accessWidener);
    }

    if (mod.generatesData()) {
      project
          .getExtensions()
          .getByType(FabricApiExtension.class)
          .configureDataGeneration(datagen -> datagen.getClient().set(false));
    }

    configureRuns(project, loom);
    configureClientTests(project, sourceSets, main, client);
    configureTests(project);
    addDependencies(project.getDependencies(), mod.getVersions());
    expandModJson(project, "processResources", mod.getVersions());
  }

  private static void configureRuns(Project project, LoomGradleExtensionAPI loom) {
    loom.getRuns()
        .named("client")
        .configure(run -> run.getProgramArguments().addAll("--username", "DevPlayer"));
    String report =
        project.getLayout().getBuildDirectory().file(GAMETEST_REPORT).get().getAsFile().getPath();
    RunConfigSettings gametest =
        loom.getRuns()
            .create(
                "gametest",
                run -> {
                  run.server();
                  run.getDisplayName().set("Game Test");
                  run.getJvmArguments().addAll("-ea", "-XX:+ExitOnOutOfMemoryError");
                  run.getRunDirectory().set(project.file(GAMETEST_DIR));
                  run.getProgramArguments().add("--nogui");
                  run.getSystemProperties().put("fabric-api.gametest", "true");
                  run.getSystemProperties().put("fabric-api.gametest.report-file", report);
                });
    loom.getRuns()
        .create(
            "gametestServer",
            run -> {
              run.inherit(gametest);
              run.getDisplayName().set("Game Test Server");
            });
    loom.getRuns()
        .create(
            "serverSmoke",
            run -> {
              run.server();
              run.getDisplayName().set("Server Smoke Boot");
              run.getRunDirectory().set(project.file(SERVER_SMOKE_DIR));
              run.getProgramArguments().add("--nogui");
            });

    Path world = project.file(GAMETEST_DIR).toPath().resolve("world");
    project
        .getTasks()
        .named(name -> name.equals("runGametest"))
        .configureEach(
            task -> {
              task.getTimeout().set(GAMETEST_TIMEOUT);
              task.doFirst(unused -> deleteTree(world));
            });
  }

  private static void configureClientTests(
      Project project, SourceSetContainer sourceSets, SourceSet main, SourceSet client) {
    SourceSet test = sourceSets.getByName(SourceSet.TEST_SOURCE_SET_NAME);
    SourceSet clientTest = sourceSets.create("clientTest");
    clientTest.setCompileClasspath(
        clientTest
            .getCompileClasspath()
            .plus(client.getCompileClasspath())
            .plus(client.getOutput())
            .plus(main.getOutput())
            .plus(test.getOutput()));
    clientTest.setRuntimeClasspath(
        clientTest
            .getRuntimeClasspath()
            .plus(client.getRuntimeClasspath())
            .plus(client.getCompileClasspath())
            .plus(client.getOutput())
            .plus(main.getOutput())
            .plus(test.getOutput()));

    project
        .getTasks()
        .register(
            "clientTest",
            Test.class,
            task -> {
              task.setGroup("verification");
              task.setDescription("Runs client-side unit tests.");
              task.setTestClassesDirs(clientTest.getOutput().getClassesDirs());
              task.setClasspath(clientTest.getRuntimeClasspath());
            });
  }

  private static void configureTests(Project project) {
    int processes = testProcesses(Runtime.getRuntime().availableProcessors());
    project
        .getTasks()
        .withType(Test.class)
        .configureEach(
            test -> {
              test.systemProperty(EXTENSION_AUTODETECTION, "true");
              test.setMaxParallelForks(processes);
            });
  }

  static int testProcesses(int processors) {
    return Math.max(1, processors / 2);
  }

  private static void addDependencies(DependencyHandler dependencies, SharedVersions versions) {
    dependencies.add("minecraft", "com.mojang:minecraft:" + versions.minecraft());
    dependencies.add("mappings", "net.fabricmc:yarn:" + versions.yarnMappings() + ":v2");
    dependencies.add("modImplementation", "net.fabricmc:fabric-loader:" + versions.loader());
    dependencies.add(
        "modImplementation", "net.fabricmc.fabric-api:fabric-api:" + versions.fabricApi());

    for (String sourceSet : new String[] {"test", "clientTest"}) {
      dependencies.add(
          sourceSet + "Implementation", "org.junit.jupiter:junit-jupiter:" + versions.junit());
      dependencies.add(
          sourceSet + "Implementation", "org.mockito:mockito-core:" + versions.mockito());
      dependencies.add(
          sourceSet + "Implementation", "org.mockito:mockito-junit-jupiter:" + versions.mockito());
      dependencies.add(sourceSet + "RuntimeOnly", "org.junit.platform:junit-platform-launcher");
      dependencies.add(sourceSet + "RuntimeOnly", TEST_SUPPORT + versions.library());
    }
    dependencies.add("testImplementation", "net.fabricmc:fabric-loader-junit:" + versions.loader());
  }

  static void expandModJson(Project project, String processResources, SharedVersions versions) {
    project
        .getTasks()
        .named(processResources, ProcessResources.class)
        .configure(
            task -> {
              Map<String, String> values = new LinkedHashMap<>();
              values.put("version", project.getVersion().toString());
              values.put("group", project.getGroup().toString());
              values.put("minecraftVersion", versions.minecraft());
              values.put("loaderVersion", versions.loader());
              values.put("fabricVersion", versions.fabricApi());
              values.put("geckolibVersion", versions.geckolib());
              task.getInputs().properties(values);
              task.filesMatching("fabric.mod.json", file -> file.expand(values));
            });
  }

  private static void deleteTree(Path root) {
    if (!Files.exists(root)) {
      return;
    }
    try (Stream<Path> paths = Files.walk(root)) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Could not delete " + root, e);
    }
  }
}
