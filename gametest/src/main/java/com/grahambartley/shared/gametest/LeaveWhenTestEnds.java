package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.GameTestStateAccessor;
import com.grahambartley.shared.gametest.mixin.TestContextAccessor;
import java.util.Collection;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestListener;
import net.minecraft.test.TestRunContext;

final class LeaveWhenTestEnds implements TestListener {

  private final ServerPlayerEntity player;

  private LeaveWhenTestEnds(ServerPlayerEntity player) {
    this.player = player;
  }

  static void attach(TestContext context, ServerPlayerEntity player) {
    GameTestState test = ((TestContextAccessor) context).getRunningGametest();
    Collection<TestListener> listeners = ((GameTestStateAccessor) test).getTestListeners();
    List<TestListener> later = List.copyOf(listeners);
    listeners.clear();
    listeners.add(new LeaveWhenTestEnds(player));
    listeners.addAll(later);
  }

  @Override
  public void onStarted(GameTestState test) {}

  @Override
  public void onPassed(GameTestState test, TestRunContext context) {
    end();
  }

  @Override
  public void onFailed(GameTestState test, TestRunContext context) {
    end();
  }

  @Override
  public void onRetry(GameTestState previous, GameTestState next, TestRunContext context) {
    end();
  }

  private void end() {
    TestPlayers.leave(player);
    JoinedPlayers.forget(player);
  }
}
