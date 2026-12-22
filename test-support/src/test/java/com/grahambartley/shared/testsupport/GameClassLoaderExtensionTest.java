package com.grahambartley.shared.testsupport;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.Extension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor.Invocation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GameClassLoaderExtensionTest {

  private static final GameClassLoaderExtension EXTENSION = new GameClassLoaderExtension();

  private static URLClassLoader gameLoader;
  private static Class<?> testClass;

  @FunctionalInterface
  private interface Interception {
    Object run(Invocation<Object> invocation, ExtensionContext context) throws Throwable;
  }

  @FunctionalInterface
  private interface Body {
    void run() throws Throwable;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  enum Kind {
    CONSTRUCTOR((i, c) -> EXTENSION.interceptTestClassConstructor(i, null, c)),
    BEFORE_ALL((i, c) -> none(() -> EXTENSION.interceptBeforeAllMethod((Invocation) i, null, c))),
    BEFORE_EACH((i, c) -> none(() -> EXTENSION.interceptBeforeEachMethod((Invocation) i, null, c))),
    TEST((i, c) -> none(() -> EXTENSION.interceptTestMethod((Invocation) i, null, c))),
    TEST_FACTORY((i, c) -> EXTENSION.interceptTestFactoryMethod(i, null, c)),
    TEST_TEMPLATE(
        (i, c) -> none(() -> EXTENSION.interceptTestTemplateMethod((Invocation) i, null, c))),
    DYNAMIC_TEST((i, c) -> none(() -> EXTENSION.interceptDynamicTest((Invocation) i, null, c))),
    AFTER_EACH((i, c) -> none(() -> EXTENSION.interceptAfterEachMethod((Invocation) i, null, c))),
    AFTER_ALL((i, c) -> none(() -> EXTENSION.interceptAfterAllMethod((Invocation) i, null, c)));

    private final Interception interception;

    Kind(Interception interception) {
      this.interception = interception;
    }

    private static Object none(Body body) throws Throwable {
      body.run();
      return null;
    }
  }

  @BeforeAll
  static void loadTheTestClassInItsOwnLoader() throws ClassNotFoundException {
    URL classes = StubTest.class.getProtectionDomain().getCodeSource().getLocation();
    gameLoader = new URLClassLoader(new URL[] {classes}, null);
    testClass = Class.forName(StubTest.class.getName(), false, gameLoader);
  }

  @AfterAll
  static void closeTheLoader() throws Exception {
    gameLoader.close();
  }

  @Test
  void theTestClassComesFromALoaderOtherThanTheCallers() {
    assertSame(gameLoader, testClass.getClassLoader());
    assertNotSame(GameClassLoaderExtensionTest.class.getClassLoader(), gameLoader);
  }

  @ParameterizedTest
  @EnumSource(Kind.class)
  void runsTheInvocationInTheTestClassLoaderAndRestoresTheCallers(Kind kind) throws Throwable {
    ClassLoader caller = new ClassLoader(null) {};
    AtomicReference<ClassLoader> seen = new AtomicReference<>();
    Invocation<Object> invocation =
        () -> {
          seen.set(Thread.currentThread().getContextClassLoader());
          return null;
        };

    inCaller(caller, () -> kind.interception.run(invocation, contextFor(testClass)));

    assertSame(gameLoader, seen.get());
  }

  @ParameterizedTest
  @EnumSource(Kind.class)
  void returnsWhatTheInvocationReturns(Kind kind) throws Throwable {
    Object result = new Object();
    Object expected = kind == Kind.CONSTRUCTOR || kind == Kind.TEST_FACTORY ? result : null;

    Object returned = kind.interception.run(() -> result, contextFor(testClass));

    assertSame(expected, returned);
  }

  @ParameterizedTest
  @EnumSource(Kind.class)
  void restoresTheCallersLoaderWhenTheInvocationThrows(Kind kind) throws Throwable {
    ClassLoader caller = new ClassLoader(null) {};
    IllegalStateException failure = new IllegalStateException("boom");
    Invocation<Object> invocation =
        () -> {
          throw failure;
        };

    inCaller(
        caller,
        () ->
            assertSame(
                failure,
                assertThrows(
                    IllegalStateException.class,
                    () -> kind.interception.run(invocation, contextFor(testClass)))));
  }

  @Test
  void aContextWithoutATestClassTakesTheLoaderOfTheNearestOneAboveIt() throws Throwable {
    ExtensionContext dynamicTest =
        context(
            Optional.empty(),
            Optional.of(context(Optional.empty(), Optional.of(contextFor(testClass)))));
    AtomicReference<ClassLoader> seen = new AtomicReference<>();

    EXTENSION.interceptDynamicTest(
        () -> {
          seen.set(Thread.currentThread().getContextClassLoader());
          return null;
        },
        null,
        dynamicTest);

    assertSame(gameLoader, seen.get());
  }

  @Test
  void aContextWithNoTestClassAboveItIsRefusedWithoutRunningTheInvocation() throws Throwable {
    ClassLoader caller = new ClassLoader(null) {};
    AtomicBoolean ran = new AtomicBoolean();
    ExtensionContext engine = context(Optional.empty(), Optional.empty());
    doReturn("[engine:junit-jupiter]").when(engine).getUniqueId();
    AtomicReference<IllegalStateException> refusal = new AtomicReference<>();

    inCaller(
        caller,
        () ->
            refusal.set(
                assertThrows(
                    IllegalStateException.class,
                    () ->
                        EXTENSION.interceptDynamicTest(
                            () -> {
                              ran.set(true);
                              return null;
                            },
                            null,
                            engine))));

    assertFalse(ran.get());
    assertTrue(
        refusal.get().getMessage().contains("[engine:junit-jupiter]"), refusal.get().getMessage());
  }

  @Test
  void isRegisteredForJunitAutodetection() {
    assertTrue(
        ServiceLoader.load(Extension.class).stream()
            .anyMatch(provider -> provider.type() == GameClassLoaderExtension.class));
  }

  private static ExtensionContext contextFor(Class<?> testClass) {
    return context(Optional.of(testClass), Optional.empty());
  }

  private static ExtensionContext context(
      Optional<Class<?>> testClass, Optional<ExtensionContext> parent) {
    ExtensionContext context = mock(ExtensionContext.class);
    doReturn(testClass).when(context).getTestClass();
    doReturn(parent).when(context).getParent();
    return context;
  }

  private static void inCaller(ClassLoader caller, Body body) throws Throwable {
    Thread thread = Thread.currentThread();
    ClassLoader original = thread.getContextClassLoader();
    thread.setContextClassLoader(caller);
    try {
      body.run();
      assertSame(caller, thread.getContextClassLoader());
    } finally {
      thread.setContextClassLoader(original);
    }
  }

  static final class StubTest {}
}
