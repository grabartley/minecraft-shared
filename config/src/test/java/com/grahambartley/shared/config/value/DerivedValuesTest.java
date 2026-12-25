package com.grahambartley.shared.config.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DerivedValuesTest {

  private record Timing(int delay) {}

  @Test
  @DisplayName("the result is built once per set of values and again when they change")
  void buildsOncePerChange() {
    final DeclaredSetting<Integer> delay = DeclaredSetting.integer("delay", 40, 1, 600);
    DeclaredSpec.builder("derived_test").section("general", delay).build();
    final AtomicReference<ConfigValues> values =
        new AtomicReference<>(SettingValues.defaults(List.of(delay)));
    final DerivedValues<Timing> timing =
        new DerivedValues<>(values::get, now -> new Timing(now.get(delay)));

    final Timing first = timing.get();
    assertEquals(new Timing(40), first);
    assertSame(first, timing.get());

    values.set(values.get().with(delay, 80));
    assertEquals(new Timing(80), timing.get());
  }

  @Test
  @DisplayName("equal values handed over as another object keep the built result")
  void keepsTheResultForEqualValues() {
    final DeclaredSetting<Integer> delay = DeclaredSetting.integer("delay", 40, 1, 600);
    DeclaredSpec.builder("derived_test").section("general", delay).build();
    final DerivedValues<Timing> timing =
        new DerivedValues<>(
            () -> SettingValues.defaults(List.of(delay)), now -> new Timing(now.get(delay)));
    assertSame(timing.get(), timing.get());
  }
}
