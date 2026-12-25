package com.grahambartley.shared.testserver.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class ScheduledTasksGameTest implements FabricGameTest {

  private static final int POLLING_LOOPS = 4;
  private static final int TASKS = 20;
  private static final int DUE = 6;
  private static final int CHECKED = 10;

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "scheduled-tasks")
  public void tasksRunOnTheirTickInOrderBesidePollingLoops(TestContext context) {
    List<String> ran = new ArrayList<>();
    for (int loop = 0; loop < POLLING_LOOPS; loop++) {
      poll(context);
    }
    for (int task = 0; task < TASKS; task++) {
      int number = task;
      context.runAtTick(DUE, () -> ran.add(entry(number, context.getTick())));
    }
    context.runAtTick(
        CHECKED,
        () -> {
          List<String> expected =
              IntStream.range(0, TASKS).mapToObj(number -> entry(number, DUE)).toList();
          context.assertTrue(
              ran.equals(expected), "Tasks should run in order on tick " + DUE + ", ran " + ran);
          context.complete();
        });
  }

  private static void poll(TestContext context) {
    if (context.getTick() < CHECKED) {
      context.waitAndRun(1, () -> poll(context));
    }
  }

  private static String entry(int task, long tick) {
    return task + "@" + tick;
  }
}
