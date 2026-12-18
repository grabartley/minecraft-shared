package com.grahambartley.shared.config.client.screen;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public final class SettingRow extends ConfigListWidget.Row {

  private final TextRenderer font;
  private final ClickableWidget control;
  private final BooleanSupplier problem;
  private final List<String> label;
  private final List<String> hint;
  private final List<String> description;
  private final List<OrderedText> tooltipLines;
  private final Consumer<List<OrderedText>> tooltip;

  public SettingRow(
      final TextRenderer font,
      final Parts parts,
      final ClickableWidget control,
      final BooleanSupplier problem,
      final int labelWidth,
      final int tooltipWidth,
      final Consumer<List<OrderedText>> tooltip) {
    this.font = font;
    this.control = control;
    this.problem = problem;
    this.label = TextFit.wrap(parts.label().getString(), labelWidth, font::getWidth);
    this.hint = TextFit.wrap(parts.hint().getString(), labelWidth, font::getWidth);
    this.description =
        TextFit.fit(
            parts.description().getString(),
            labelWidth,
            ConfigLayout.MAX_DESCRIPTION_LINES,
            font::getWidth);
    this.tooltipLines = TextRows.tooltip(font, parts.tooltip(), tooltipWidth);
    this.tooltip = tooltip;
  }

  public ClickableWidget control() {
    return control;
  }

  @Override
  public int height() {
    return ConfigLayout.settingHeight(label.size(), hint.size(), description.size());
  }

  @Override
  public void render(
      final DrawContext context,
      final int index,
      final int y,
      final int x,
      final int width,
      final int height,
      final int mouseX,
      final int mouseY,
      final boolean hovered,
      final float delta) {
    control.setX(ConfigLayout.controlX(x, width));
    control.setY(ConfigLayout.controlY(y, height));
    control.render(context, mouseX, mouseY, delta);
    int line = y + ConfigLayout.ROW_PADDING;
    final int labelColour = problem.getAsBoolean() ? TextRows.RED : TextRows.WHITE;
    for (final String text : label) {
      context.drawTextWithShadow(font, text, x, line, labelColour);
      line += ConfigLayout.LINE_HEIGHT;
    }
    for (final String text : hint) {
      context.drawTextWithShadow(font, text, x, line, TextRows.GREY);
      line += ConfigLayout.LINE_HEIGHT;
    }
    for (final String text : description) {
      context.drawTextWithShadow(font, text, x, line, TextRows.GREY);
      line += ConfigLayout.LINE_HEIGHT;
    }
    if (hovered && !tooltipLines.isEmpty()) {
      tooltip.accept(tooltipLines);
    }
  }

  @Override
  public List<? extends Element> children() {
    return List.of(control);
  }

  @Override
  public List<? extends Selectable> selectableChildren() {
    return List.of(control);
  }

  public record Parts(Text label, Text hint, Text description, List<Text> tooltip) {}
}
