package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.artifacts.repositories.MavenArtifactRepository;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.tasks.Jar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectConventionsTest {

  @TempDir Path folder;

  @Test
  void gradlePropertiesSetTheVersionGroupAndArchiveName() {
    Project project =
        ModProjects.applied(
            folder, "mod_version=1.4.0\nmaven_group=com.example\narchives_base_name=sample\n");

    assertEquals("1.4.0", project.getVersion().toString());
    assertEquals("com.example", project.getGroup().toString());
    assertEquals("sample", archivesName(project));
  }

  @Test
  void theArchiveIsNamedAfterTheModByDefault() {
    assertEquals("sample_mod", archivesName(ModProjects.applied(folder)));
  }

  @Test
  void aVersionSetBeforeThePluginIsKept() {
    Project project = ModProjects.unapplied(folder, "mod_version=1.4.0\n");
    project.setVersion("2.0.0");

    project.getPluginManager().apply(ModPlugin.class);

    assertEquals("2.0.0", project.getVersion().toString());
  }

  @Test
  void theSharedAndGeckolibMavensAreAdded() {
    Project project = ModProjects.applied(folder);

    List<URI> urls =
        project.getRepositories().withType(MavenArtifactRepository.class).stream()
            .map(MavenArtifactRepository::getUrl)
            .toList();
    assertTrue(
        urls.containsAll(
            List.of(
                URI.create(ProjectConventions.SHARED_MAVEN),
                URI.create(ProjectConventions.GECKOLIB_MAVEN))),
        urls.toString());
  }

  @Test
  void javaCompilesForJava21() {
    Project project = ModProjects.applied(folder);
    JavaPluginExtension java = project.getExtensions().getByType(JavaPluginExtension.class);

    assertEquals(JavaVersion.VERSION_21, java.getSourceCompatibility());
    assertEquals(JavaVersion.VERSION_21, java.getTargetCompatibility());
    assertEquals(
        21,
        project
            .getTasks()
            .named("compileJava", JavaCompile.class)
            .get()
            .getOptions()
            .getRelease()
            .get());
  }

  @Test
  void aSourcesJarIsBuilt() {
    Project project = ModProjects.applied(folder);

    assertTrue(project.getTasks().getNames().contains("sourcesJar"));
  }

  @Test
  void theLicenseShipsInTheJarUnderTheModsName() throws IOException {
    Files.writeString(folder.resolve("LICENSE"), "MIT License");
    Project project = ModProjects.applied(folder);
    Jar jar = project.getTasks().named("jar", Jar.class).get();

    assertTrue(
        jar.getSource().getFiles().contains(folder.resolve("LICENSE").toRealPath().toFile()));
    assertEquals("sample_mod", jar.getInputs().getProperties().get("archivesName"));
  }

  private static String archivesName(Project project) {
    return project.getExtensions().getByType(BasePluginExtension.class).getArchivesName().get();
  }
}
