package com.grahambartley.shared.gradle;

import java.io.File;
import org.gradle.api.JavaVersion;
import org.gradle.api.Project;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.tasks.Jar;

final class ProjectConventions {

  static final int JAVA_RELEASE = 21;
  static final String SHARED_MAVEN = "https://grabartley.github.io/minecraft-shared";
  static final String GECKOLIB_MAVEN = "https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/";

  private ProjectConventions() {}

  static void apply(Project project, ModExtension mod) {
    project.getPluginManager().apply("java");

    if (Project.DEFAULT_VERSION.equals(project.getVersion().toString())) {
      String modVersion = project.getProviders().gradleProperty("mod_version").getOrNull();
      if (modVersion != null) {
        project.setVersion(modVersion);
      }
    }
    String group = project.getProviders().gradleProperty("maven_group").getOrNull();
    if (group != null) {
      project.setGroup(group);
    }
    String archivesName = project.getProviders().gradleProperty("archives_base_name").getOrNull();
    project
        .getExtensions()
        .getByType(BasePluginExtension.class)
        .getArchivesName()
        .set(archivesName != null ? archivesName : mod.getId());

    project
        .getRepositories()
        .maven(
            repository -> {
              repository.setName("Minecraft Shared");
              repository.setUrl(SHARED_MAVEN);
              repository.content(content -> content.includeGroup("com.grahambartley.shared"));
            });
    project
        .getRepositories()
        .maven(
            repository -> {
              repository.setName("GeckoLib");
              repository.setUrl(GECKOLIB_MAVEN);
              repository.content(content -> content.includeGroup("software.bernie.geckolib"));
            });

    JavaPluginExtension java = project.getExtensions().getByType(JavaPluginExtension.class);
    java.withSourcesJar();
    java.setSourceCompatibility(JavaVersion.toVersion(JAVA_RELEASE));
    java.setTargetCompatibility(JavaVersion.toVersion(JAVA_RELEASE));
    project
        .getTasks()
        .withType(JavaCompile.class)
        .configureEach(compile -> compile.getOptions().getRelease().set(JAVA_RELEASE));

    File license = project.file("LICENSE");
    project
        .getTasks()
        .named("jar", Jar.class)
        .configure(
            jar -> {
              String suffix = jar.getArchiveBaseName().get();
              jar.getInputs().property("archivesName", suffix);
              if (license.isFile()) {
                jar.from(license, spec -> spec.rename(name -> name + "_" + suffix));
              }
            });
  }
}
