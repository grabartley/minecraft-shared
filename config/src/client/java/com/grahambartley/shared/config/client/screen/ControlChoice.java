package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.spec.BoolKind;
import com.grahambartley.shared.config.spec.ChoiceKind;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.IntegerKind;
import com.grahambartley.shared.config.spec.SettingKind;

public enum ControlChoice {
  TOGGLE,
  CYCLE,
  SLIDER,
  FIELD,
  LIST;

  public static final int MAX_SLIDER_STEPS = ConfigLayout.CONTROL_WIDTH;

  public static ControlChoice of(final SettingKind<?> kind) {
    return switch (kind) {
      case BoolKind bool -> TOGGLE;
      case ChoiceKind<?> choice -> CYCLE;
      case IntegerKind integer -> sliderOrField(integer.steps());
      case DecimalKind decimal -> sliderOrField(decimal.steps());
      case IdentifierListKind list -> LIST;
    };
  }

  static ControlChoice sliderOrField(final long steps) {
    return steps <= MAX_SLIDER_STEPS ? SLIDER : FIELD;
  }
}
