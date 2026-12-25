package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShowStoreProjectsTest {

  @TempDir Path folder;

  @ParameterizedTest(name = "\"{0}\" prints curseforge={1}")
  @CsvSource({"' 1234567 ', 1234567", "'', ''"})
  void bothProjectsArePrintedWithAnEmptyIdForAModNotOnCurseforge(String set, String printed) {
    assertEquals(List.of("modrinth=heistcraft", "curseforge=" + printed), task(set).lines());
  }

  @Test
  void aCurseforgeIdThatIsNotANumberFails() {
    GradleException error = assertThrows(GradleException.class, task("heistcraft")::lines);
    assertTrue(error.getMessage().contains("curseforge_project_id"), error.getMessage());
  }

  private ShowStoreProjects task(String curseforge) {
    ShowStoreProjects task =
        ProjectBuilder.builder()
            .withProjectDir(folder.toFile())
            .build()
            .getTasks()
            .register("show", ShowStoreProjects.class)
            .get();
    task.getModrinthProject().set("heistcraft");
    task.getCurseforgeProject().set(curseforge);
    return task;
  }
}
