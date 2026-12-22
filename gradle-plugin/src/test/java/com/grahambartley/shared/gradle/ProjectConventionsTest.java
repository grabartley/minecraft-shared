package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.repositories.MavenArtifactRepository;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.tasks.Jar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
  void sharedMavenPointsTheSharedModulesAtAFolderRelativeToTheMod() throws IOException {
    Project project =
        ModProjects.applied(
            folder.resolve("mod"),
            ProjectConventions.SHARED_MAVEN_PROPERTY + "=../release-repository\n");
    project.getGradle().getStartParameter().setOffline(true);
    publish(folder.resolve("release-repository"), "com.grahambartley.shared", "lib", "1.0");
    Configuration configuration =
        project
            .getConfigurations()
            .detachedConfiguration(
                project.getDependencies().create("com.grahambartley.shared:lib:1.0"));
    configuration.setTransitive(false);

    List<URI> urls =
        project.getRepositories().withType(MavenArtifactRepository.class).stream()
            .map(MavenArtifactRepository::getUrl)
            .toList();
    assertFalse(urls.contains(URI.create(ProjectConventions.SHARED_MAVEN)), urls.toString());
    assertEquals(1, configuration.resolve().size());
  }

  @ParameterizedTest
  @CsvSource({
    "com.grahambartley.shared, false",
    "software.bernie.geckolib, false",
    "com.example, true"
  })
  void sharedAndGeckolibComeOnlyFromTheirOwnMavens(String group, boolean resolved)
      throws IOException {
    Project project = ModProjects.applied(folder);
    project.getGradle().getStartParameter().setOffline(true);
    Path local = folder.resolve("local-maven");
    publish(local, group, "lib", "1.0");
    project.getRepositories().maven(repository -> repository.setUrl(local.toUri()));
    Configuration configuration =
        project
            .getConfigurations()
            .detachedConfiguration(project.getDependencies().create(group + ":lib:1.0"));
    configuration.setTransitive(false);

    List<String> unresolved =
        configuration
            .getResolvedConfiguration()
            .getLenientConfiguration()
            .getUnresolvedModuleDependencies()
            .stream()
            .map(dependency -> rootCause(dependency.getProblem()).getMessage())
            .toList();
    if (resolved) {
      assertEquals(List.of(), unresolved);
    } else {
      assertEquals(1, unresolved.size(), unresolved.toString());
      assertTrue(unresolved.get(0).contains("offline mode"), unresolved.toString());
    }
  }

  private static Throwable rootCause(Throwable problem) {
    Throwable cause = problem;
    while (cause.getCause() != null) {
      cause = cause.getCause();
    }
    return cause;
  }

  private static void publish(Path repository, String group, String name, String version)
      throws IOException {
    Path folder = repository.resolve(group.replace('.', '/')).resolve(name).resolve(version);
    Files.createDirectories(folder);
    String file = name + "-" + version;
    Files.writeString(
        folder.resolve(file + ".pom"),
        "<project><modelVersion>4.0.0</modelVersion><groupId>"
            + group
            + "</groupId>"
            + "<artifactId>"
            + name
            + "</artifactId><version>"
            + version
            + "</version></project>");
    try (JarOutputStream jar =
        new JarOutputStream(Files.newOutputStream(folder.resolve(file + ".jar")))) {
      jar.putNextEntry(new JarEntry("empty"));
    }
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
