package com.grahambartley.shared.gradle;

import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "It only prints its inputs")
public abstract class ShowStoreProjects extends DefaultTask {

  @Input
  public abstract Property<String> getModrinthProject();

  @Input
  public abstract Property<String> getCurseforgeProject();

  @TaskAction
  public void show() {
    lines().forEach(getLogger()::quiet);
  }

  List<String> lines() {
    String curseforge = getCurseforgeProject().get();
    return List.of(
        "modrinth=" + getModrinthProject().get(),
        "curseforge="
            + (curseforge.isBlank() ? "" : StoreConventions.curseforgeProject(curseforge)));
  }
}
