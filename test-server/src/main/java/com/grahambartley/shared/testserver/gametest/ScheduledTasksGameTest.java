package com.grahambartley.shared.testserver.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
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
    List<List<Long>> polled = new ArrayList<>();
    List<Long> everyTick = new ArrayList<>();
    long start = context.getTick();
    for (int loop = 0; loop < POLLING_LOOPS; loop++) {
      List<Long> ticks = new ArrayList<>();
      polled.add(ticks);
      poll(context, 1, ticks);
    }
    context.runAtEveryTick(() -> everyTick.add(context.getTick()));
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
          List<Long> before = LongStream.range(start, CHECKED).boxed().toList();
          for (List<Long> ticks : polled) {
            context.assertTrue(
                ticks.stream().filter(tick -> tick < CHECKED).toList().equals(before),
                "A polling loop should run on every tick, ran on " + ticks);
          }
          context.assertTrue(
              everyTick.containsAll(LongStream.range(start + 1, CHECKED).boxed().toList()),
              "A task for every tick should run on every tick, ran on " + everyTick);
          context.complete();
        });
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "scheduled-tasks-now")
  public void aTaskScheduledForNowByAnotherRunsOnTheNextTick(TestContext context) {
    List<Long> ticks = new ArrayList<>();
    long start = context.getTick();
    poll(context, 0, ticks);
    context.runAtTick(
        CHECKED,
        () -> {
          List<Long> expected =
              LongStream.concat(LongStream.of(start), LongStream.range(start, CHECKED))
                  .boxed()
                  .toList();
          context.assertTrue(
              ticks.equals(expected),
              "A loop with no wait should run once a tick, ran on " + ticks);
          context.complete();
        });
  }

  private static void poll(TestContext context, int wait, List<Long> ticks) {
    ticks.add(context.getTick());
    if (context.getTick() < CHECKED) {
      context.waitAndRun(wait, () -> poll(context, wait, ticks));
    }
  }

  private static String entry(int task, long tick) {
    return task + "@" + tick;
  }
}
