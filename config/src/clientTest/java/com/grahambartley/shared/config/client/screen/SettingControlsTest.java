package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.client.api.CustomRow;
import com.grahambartley.shared.config.spec.DecimalKind;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.IntegerKind;
import com.grahambartley.shared.config.spec.RuntimeChoiceKind;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SettingControlsTest {

  private static final DeclaredSetting<Integer> POSITIVE =
      DeclaredSetting.integer("positive", 5, 0, 99999);
  private static final DeclaredSetting<Integer> SIGNED =
      DeclaredSetting.integer("signed", 5, -99999, 99999);
  private static final DeclaredSetting<Double> FRACTION =
      DeclaredSetting.decimal("fraction", 1, 0, 9999, 0.5);
  private static final DeclaredSetting<Double> SIGNED_FRACTION =
      DeclaredSetting.decimal("signed_fraction", 1, -9999, 9999, 0.5);

  private static final int VANILLA_EDITABLE = 0xE0E0E0;
  private static final int VANILLA_UNEDITABLE = 0x707070;
  private static final TextRenderer FONT = font();

  private final TestSpecs specs = new TestSpecs();

  static Stream<Arguments> typed() {
    return Stream.of(
        Arguments.of(POSITIVE, "", true),
        Arguments.of(POSITIVE, "120", true),
        Arguments.of(POSITIVE, "-1", false),
        Arguments.of(POSITIVE, "1.5", false),
        Arguments.of(POSITIVE, "1a", false),
        Arguments.of(SIGNED, "-", true),
        Arguments.of(SIGNED, "-12", true),
        Arguments.of(SIGNED, "1-2", false),
        Arguments.of(FRACTION, "2.5", true),
        Arguments.of(FRACTION, ".5", true),
        Arguments.of(FRACTION, "-2.5", false),
        Arguments.of(FRACTION, "2.5.1", false),
        Arguments.of(SIGNED_FRACTION, "-2.5", true),
        Arguments.of(SIGNED_FRACTION, "2e3", false));
  }

  @ParameterizedTest(name = "{0} accepts \"{1}\": {2}")
  @MethodSource("typed")
  @DisplayName("a number field only lets through text that can become a number in its range")
  void allowed(final DeclaredSetting<?> setting, final String text, final boolean expected) {
    assertEquals(expected, SettingControls.allowed(setting).test(text));
  }

  @Test
  @DisplayName("a setting that is not a number has no text field")
  void notANumber() {
    assertThrows(
        IllegalArgumentException.class,
        () -> SettingControls.allowed(DeclaredSetting.bool("flag", true)));
  }

  @Test
  @DisplayName("bool toggles, choices cycle and ids open their own screen")
  void kinds() {
    assertEquals(SettingControls.Choice.TOGGLE, SettingControls.Choice.of(specs.enabled.kind()));
    assertEquals(SettingControls.Choice.CYCLE, SettingControls.Choice.of(specs.mode.kind()));
    assertEquals(SettingControls.Choice.NAMES, SettingControls.Choice.of(new RuntimeChoiceKind()));
    assertEquals(SettingControls.Choice.LIST, SettingControls.Choice.of(specs.items.kind()));
    assertEquals(SettingControls.Choice.LIST, SettingControls.Choice.of(specs.blocks.kind()));
  }

  @Test
  @DisplayName("a range of at most 100 steps is a slider, more is a text field")
  void sliderOrField() {
    assertEquals(SettingControls.Choice.SLIDER, SettingControls.Choice.of(new IntegerKind(0, 100)));
    assertEquals(SettingControls.Choice.FIELD, SettingControls.Choice.of(new IntegerKind(0, 101)));
    assertEquals(
        SettingControls.Choice.SLIDER, SettingControls.Choice.of(new DecimalKind(0, 10, 0.1)));
    assertEquals(
        SettingControls.Choice.FIELD, SettingControls.Choice.of(new DecimalKind(0, 10, 0.05)));
    assertEquals(
        SettingControls.Choice.FIELD,
        SettingControls.Choice.of(new IntegerKind(Integer.MIN_VALUE, Integer.MAX_VALUE)));
    assertEquals(SettingControls.Choice.FIELD, SettingControls.Choice.of(specs.delay.kind()));
  }

  private static TextRenderer font() {
    final TextRenderer font = mock(TextRenderer.class);
    when(font.trimToWidth(anyString(), anyInt())).thenAnswer(call -> call.getArgument(0));
    return font;
  }

  private static DeclaredSetting<Integer> customField() {
    final DeclaredSetting<Integer> setting =
        DeclaredSetting.integer("field", 5, 0, 99999).customRow();
    CustomRow.register(
        setting,
        row -> {
          final TextFieldWidget field = new TextFieldWidget(FONT, 0, 0, 100, 20, Text.empty());
          field.setText(row.value().toString());
          return field;
        });
    return setting;
  }

  static Stream<Arguments> fields() {
    return Stream.of(
        Arguments.of(DeclaredSetting.integer("field", 5, 0, 99999), true, VANILLA_EDITABLE),
        Arguments.of(DeclaredSetting.integer("field", 5, 0, 99999), false, VANILLA_UNEDITABLE),
        Arguments.of(customField(), true, VANILLA_EDITABLE),
        Arguments.of(customField(), false, VANILLA_UNEDITABLE));
  }

  @ParameterizedTest
  @MethodSource("fields")
  @DisplayName("a text field is grey and inactive only for a player who cannot edit it")
  void readOnlyField(
      final DeclaredSetting<Integer> setting, final boolean editable, final int colour) {
    final DrawContext context = mock(DrawContext.class);

    final TextFieldWidget field = (TextFieldWidget) controls(setting, editable).create(setting);
    field.renderWidget(context, 0, 0, 0);

    assertEquals(editable, field.active);
    verify(context)
        .drawTextWithShadow(eq(FONT), any(OrderedText.class), anyInt(), anyInt(), eq(colour));
  }

  @Test
  @DisplayName("a custom control its mod turned off stays off for a player who can edit")
  void customControlTurnedOff() {
    final DeclaredSetting<Integer> setting =
        DeclaredSetting.integer("off", 5, 0, 99999).customRow();
    CustomRow.register(
        setting,
        row -> {
          final TextFieldWidget field = new TextFieldWidget(FONT, 0, 0, 100, 20, Text.empty());
          field.active = false;
          return field;
        });

    assertFalse(controls(setting, true).create(setting).active);
  }

  private SettingControls controls(final DeclaredSetting<?> setting, final boolean editable) {
    final DeclaredSpec spec =
        DeclaredSpec.builder("setting_controls").section("general", setting).build();
    final ConfigDraft draft =
        new ConfigDraft(
            spec,
            List.of(),
            shown -> SettingValues.defaults(shown.clientSettings()),
            SettingValues.defaults(spec.worldSettings()),
            editable);
    return new SettingControls(FONT, draft, () -> {}, list -> {});
  }
}
