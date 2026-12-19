package com.grahambartley.shared.gametest;

import java.util.Collection;
import java.util.List;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TestListener;
import net.minecraft.test.TestRunContext;

final class LeaveWhenTestEnds implements TestListener {

  private final Runnable leave;

  private LeaveWhenTestEnds(Runnable leave) {
    this.leave = leave;
  }

  static void attachFirst(Collection<TestListener> listeners, Runnable leave) {
    List<TestListener> later = List.copyOf(listeners);
    listeners.clear();
    listeners.add(new LeaveWhenTestEnds(leave));
    listeners.addAll(later);
  }

  @Override
  public void onStarted(GameTestState test) {}

  @Override
  public void onPassed(GameTestState test, TestRunContext context) {
    leave.run();
  }

  @Override
  public void onFailed(GameTestState test, TestRunContext context) {
    leave.run();
  }

  @Override
  public void onRetry(GameTestState previous, GameTestState next, TestRunContext context) {
    leave.run();
  }
}
