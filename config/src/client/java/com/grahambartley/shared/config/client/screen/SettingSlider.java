package com.grahambartley.shared.config.client.screen;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public final class SettingSlider extends SliderWidget {

  private final int steps;
  private final IntFunction<Text> label;
  private final IntConsumer onChange;
  private int step;

  public SettingSlider(
      final int steps, final int step, final IntFunction<Text> label, final IntConsumer onChange) {
    super(
        0,
        0,
        ConfigLayout.CONTROL_WIDTH,
        ConfigLayout.CONTROL_HEIGHT,
        label.apply(step),
        steps == 0 ? 0.0D : (double) step / steps);
    this.steps = steps;
    this.step = step;
    this.label = label;
    this.onChange = onChange;
  }

  public static int stepOf(final double value, final int steps) {
    return (int) Math.round(Math.clamp(value, 0.0D, 1.0D) * steps);
  }

  @Override
  protected void updateMessage() {
    setMessage(label.apply(stepOf(value, steps)));
  }

  @Override
  protected void applyValue() {
    final int next = stepOf(value, steps);
    value = steps == 0 ? 0.0D : (double) next / steps;
    if (next != step) {
      step = next;
      onChange.accept(next);
    }
  }
}
