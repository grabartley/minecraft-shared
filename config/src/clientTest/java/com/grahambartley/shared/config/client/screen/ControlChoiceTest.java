package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.IntegerKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControlChoiceTest {

  private final TestSpecs specs = new TestSpecs();

  @Test
  @DisplayName("bool toggles, choice cycles and a list opens its own screen")
  void kinds() {
    assertEquals(ControlChoice.TOGGLE, ControlChoice.of(specs.enabled.kind()));
    assertEquals(ControlChoice.CYCLE, ControlChoice.of(specs.mode.kind()));
    assertEquals(ControlChoice.LIST, ControlChoice.of(specs.items.kind()));
  }

  @Test
  @DisplayName("a range of at most 100 steps is a slider, more is a text field")
  void sliderOrField() {
    assertEquals(ControlChoice.SLIDER, ControlChoice.of(new IntegerKind(0, 100)));
    assertEquals(ControlChoice.FIELD, ControlChoice.of(new IntegerKind(0, 101)));
    assertEquals(ControlChoice.SLIDER, ControlChoice.of(new DecimalKind(0, 10, 0.1)));
    assertEquals(ControlChoice.FIELD, ControlChoice.of(new DecimalKind(0, 10, 0.05)));
    assertEquals(
        ControlChoice.FIELD,
        ControlChoice.of(new IntegerKind(Integer.MIN_VALUE, Integer.MAX_VALUE)));
    assertEquals(ControlChoice.FIELD, ControlChoice.of(specs.delay.kind()));
  }
}
