package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TestListener;
import net.minecraft.test.TestRunContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LeaveWhenTestEndsTest {

  private final AtomicInteger left = new AtomicInteger();
  private final TestListener existing = new Silent();
  private final List<TestListener> listeners = new ArrayList<>(List.of(existing));

  @Test
  @DisplayName("it goes before the listeners already there, which can end the batch")
  void goesFirst() {
    LeaveWhenTestEnds.attachFirst(listeners, left::incrementAndGet);

    assertEquals(2, listeners.size());
    assertInstanceOf(LeaveWhenTestEnds.class, listeners.get(0));
    assertSame(existing, listeners.get(1));
  }

  @Test
  @DisplayName("the player leaves when the test passes, fails or is retried, but not at start")
  void leavesOnEveryEnd() {
    LeaveWhenTestEnds.attachFirst(listeners, left::incrementAndGet);
    TestListener listener = listeners.get(0);

    listener.onStarted(null);
    assertEquals(0, left.get());
    listener.onPassed(null, null);
    assertEquals(1, left.get());
    listener.onFailed(null, null);
    assertEquals(2, left.get());
    listener.onRetry(null, null, null);
    assertEquals(3, left.get());
  }

  private static final class Silent implements TestListener {

    @Override
    public void onStarted(GameTestState test) {}

    @Override
    public void onPassed(GameTestState test, TestRunContext context) {}

    @Override
    public void onFailed(GameTestState test, TestRunContext context) {}

    @Override
    public void onRetry(GameTestState previous, GameTestState next, TestRunContext context) {}
  }
}
