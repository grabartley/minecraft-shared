package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.client.RuntimeNames;
import com.grahambartley.shared.config.spec.BoolKind;
import com.grahambartley.shared.config.spec.ChoiceKind;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierFlagsKind;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.IntegerKind;
import com.grahambartley.shared.config.spec.RuntimeChoiceKind;
import com.grahambartley.shared.config.spec.SettingKind;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;

public final class SettingControls {

  private static final Pattern WHOLE = Pattern.compile("-?[0-9]*");
  private static final Pattern WHOLE_POSITIVE = Pattern.compile("[0-9]*");
  private static final Pattern DECIMAL = Pattern.compile("-?[0-9]*\\.?[0-9]*");
  private static final Pattern DECIMAL_POSITIVE = Pattern.compile("[0-9]*\\.?[0-9]*");
  private static final int MAX_FIELD_LENGTH = 24;

  private final TextRenderer font;
  private final ConfigDraft draft;
  private final Runnable edited;
  private final Consumer<DeclaredSetting<?>> openList;

  public SettingControls(
      final TextRenderer font,
      final ConfigDraft draft,
      final Runnable edited,
      final Consumer<DeclaredSetting<?>> openList) {
    this.font = font;
    this.draft = draft;
    this.edited = edited;
    this.openList = openList;
  }

  public ClickableWidget create(final DeclaredSetting<?> setting) {
    final ClickableWidget widget =
        setting.usesCustomRow() ? CustomRows.create(setting, draft, edited) : build(setting);
    if (!draft.editable(setting)) {
      widget.active = false;
      if (widget instanceof TextFieldWidget field) {
        field.setEditable(false);
      }
    }
    return widget;
  }

  @SuppressWarnings("unchecked")
  private ClickableWidget build(final DeclaredSetting<?> setting) {
    return switch (Choice.of(setting.kind())) {
      case TOGGLE -> toggle((DeclaredSetting<Boolean>) setting);
      case CYCLE ->
          cycle(
              (DeclaredSetting<Enum<?>>) setting,
              List.copyOf(((ChoiceKind<?>) setting.kind()).values()));
      case NAMES -> {
        final DeclaredSetting<String> named = (DeclaredSetting<String>) setting;
        yield cycle(
            named,
            RuntimeChoiceKind.options(
                RuntimeNames.of(named), draft.saved(named), draft.get(named)));
      }
      case SLIDER -> slider(setting);
      case FIELD -> field(setting);
      case LIST -> list(setting);
    };
  }

  private ClickableWidget toggle(final DeclaredSetting<Boolean> setting) {
    return CyclingButtonWidget.onOffBuilder(draft.get(setting))
        .omitKeyText()
        .build(
            0,
            0,
            ConfigLayout.CONTROL_WIDTH,
            ConfigLayout.CONTROL_HEIGHT,
            setting.label(),
            (button, value) -> change(setting, value));
  }

  private <T> ClickableWidget cycle(final DeclaredSetting<T> setting, final List<T> values) {
    return CyclingButtonWidget.<T>builder(setting::shown)
        .values(values)
        .initially(draft.get(setting))
        .omitKeyText()
        .build(
            0,
            0,
            ConfigLayout.CONTROL_WIDTH,
            ConfigLayout.CONTROL_HEIGHT,
            setting.label(),
            (button, value) -> change(setting, value));
  }

  @SuppressWarnings("unchecked")
  private ClickableWidget slider(final DeclaredSetting<?> setting) {
    if (setting.kind() instanceof IntegerKind integer) {
      final DeclaredSetting<Integer> whole = (DeclaredSetting<Integer>) setting;
      return new SettingSlider(
          (int) integer.steps(),
          draft.get(whole) - integer.min(),
          step -> whole.shown(integer.min() + step),
          step -> change(whole, integer.min() + step));
    }
    final DecimalKind decimal = (DecimalKind) setting.kind();
    final DeclaredSetting<Double> fraction = (DeclaredSetting<Double>) setting;
    return new SettingSlider(
        (int) decimal.steps(),
        decimal.stepOf(draft.get(fraction)),
        step -> fraction.shown(decimal.atStep(step)),
        step -> change(fraction, decimal.atStep(step)));
  }

  private ClickableWidget field(final DeclaredSetting<?> setting) {
    final TextFieldWidget field =
        new TextFieldWidget(
            font, 0, 0, ConfigLayout.CONTROL_WIDTH, ConfigLayout.CONTROL_HEIGHT, setting.label());
    field.setMaxLength(MAX_FIELD_LENGTH);
    field.setText(draft.typed(setting).orElseGet(() -> text(setting)));
    field.setTextPredicate(allowed(setting));
    field.setChangedListener(
        text -> {
          draft.type(setting, text);
          edited.run();
        });
    return field;
  }

  private <T> ClickableWidget list(final DeclaredSetting<T> setting) {
    return ButtonWidget.builder(
            IdentifierChoices.of(setting, draft.get(setting)).summary(),
            button -> openList.accept(setting))
        .dimensions(0, 0, ConfigLayout.CONTROL_WIDTH, ConfigLayout.CONTROL_HEIGHT)
        .build();
  }

  static Predicate<String> allowed(final DeclaredSetting<?> setting) {
    final Pattern pattern =
        switch (setting.kind()) {
          case IntegerKind integer -> integer.min() < 0 ? WHOLE : WHOLE_POSITIVE;
          case DecimalKind decimal -> decimal.min() < 0 ? DECIMAL : DECIMAL_POSITIVE;
          default -> throw new IllegalArgumentException("No text field for " + setting.id());
        };
    return text -> pattern.matcher(text).matches();
  }

  private static <T> String text(final DeclaredSetting<T> setting, final ConfigDraft draft) {
    return setting.kind().text(draft.get(setting));
  }

  private String text(final DeclaredSetting<?> setting) {
    return text(setting, draft);
  }

  private <T> void change(final DeclaredSetting<T> setting, final T value) {
    draft.set(setting, value);
    edited.run();
  }

  enum Choice {
    TOGGLE,
    CYCLE,
    NAMES,
    SLIDER,
    FIELD,
    LIST;

    private static final int MAX_SLIDER_STEPS = ConfigLayout.CONTROL_WIDTH;

    static Choice of(final SettingKind<?> kind) {
      return switch (kind) {
        case BoolKind bool -> TOGGLE;
        case ChoiceKind<?> choice -> CYCLE;
        case RuntimeChoiceKind names -> NAMES;
        case IntegerKind integer -> sliderOrField(integer.steps());
        case DecimalKind decimal -> sliderOrField(decimal.steps());
        case IdentifierListKind list -> LIST;
        case IdentifierFlagsKind flags -> LIST;
      };
    }

    private static Choice sliderOrField(final long steps) {
      return steps <= MAX_SLIDER_STEPS ? SLIDER : FIELD;
    }
  }
}
