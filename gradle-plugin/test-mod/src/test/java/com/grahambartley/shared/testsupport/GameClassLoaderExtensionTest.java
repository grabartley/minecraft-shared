package com.grahambartley.shared.testsupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.stream.Stream;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GameClassLoaderExtensionTest {

  private static ClassLoader beforeAllLoader;
  private final ClassLoader constructorLoader = contextLoader();
  private ClassLoader beforeEachLoader;

  @BeforeAll
  static void bootstrapMinecraft() {
    beforeAllLoader = contextLoader();
    SharedConstants.createGameVersion();
    Bootstrap.initialize();
  }

  @BeforeEach
  void beforeEach() {
    beforeEachLoader = contextLoader();
  }

  @AfterEach
  void afterEach() {
    assertTheGameLoaderIsTheContextLoader();
  }

  @AfterAll
  static void afterAll() {
    assertTheGameLoaderIsTheContextLoader();
  }

  @Test
  void testsRunWithTheGameClassLoaderAsTheContextLoader() {
    assertTheGameLoaderIsTheContextLoader();
  }

  @Test
  void theConstructorAndSetUpRanWithTheGameClassLoader() {
    assertSame(ItemStack.class.getClassLoader(), constructorLoader);
    assertSame(ItemStack.class.getClassLoader(), beforeAllLoader);
    assertSame(ItemStack.class.getClassLoader(), beforeEachLoader);
  }

  @RepeatedTest(2)
  void testTemplatesRunWithTheGameClassLoaderAsTheContextLoader() {
    assertTheGameLoaderIsTheContextLoader();
  }

  @TestFactory
  Stream<DynamicNode> testFactoriesAndDynamicTestsRunWithTheGameClassLoader() {
    assertTheGameLoaderIsTheContextLoader();
    return Stream.of(
        DynamicTest.dynamicTest("dynamic test", () -> assertTheGameLoaderIsTheContextLoader()),
        DynamicContainer.dynamicContainer(
            "dynamic container",
            Stream.of(
                DynamicTest.dynamicTest(
                    "nested dynamic test", () -> assertTheGameLoaderIsTheContextLoader()))));
  }

  @ParameterizedTest
  @CsvSource({"1, 1, 0", "16, 4, 12", "64, 63, 1"})
  void stacksSplitWithGeckolibLoadedAndNoSetupOfTheModsOwn(int count, int taken, int left) {
    ItemStack stack = new ItemStack(Items.BREAD, count);

    ItemStack split = stack.split(taken);

    assertEquals(taken, split.getCount());
    assertEquals(left, stack.getCount());
  }

  private static void assertTheGameLoaderIsTheContextLoader() {
    assertSame(ItemStack.class.getClassLoader(), contextLoader());
  }

  private static ClassLoader contextLoader() {
    return Thread.currentThread().getContextClassLoader();
  }
}
