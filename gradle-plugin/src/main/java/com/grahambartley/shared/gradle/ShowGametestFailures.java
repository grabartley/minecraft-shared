package com.grahambartley.shared.gradle;

import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "It only prints the report")
public abstract class ShowGametestFailures extends DefaultTask {

  @Internal
  public abstract RegularFileProperty getReport();

  @TaskAction
  public void show() {
    lines().forEach(getLogger()::quiet);
  }

  List<String> lines() {
    return GametestFailures.lines(getReport().get().getAsFile().toPath());
  }
}
