package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.spec.Setting;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.minecraft.block.Block;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.ThreePartsLayoutWidget;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class IdentifierListScreen extends Screen {

  private final Screen parent;
  private final Setting<List<Identifier>> setting;
  private final Set<Identifier> chosen;
  private final boolean editable;
  private final Consumer<List<Identifier>> onDone;
  private ThreePartsLayoutWidget layout;
  private ConfigListWidget list;

  public IdentifierListScreen(
      final Screen parent,
      final Setting<List<Identifier>> setting,
      final List<Identifier> chosen,
      final boolean editable,
      final Consumer<List<Identifier>> onDone) {
    super(setting.label());
    this.parent = parent;
    this.setting = setting;
    this.chosen = new LinkedHashSet<>(chosen);
    this.editable = editable;
    this.onDone = onDone;
  }

  @Override
  protected void init() {
    final double scroll = list == null ? 0.0D : list.getScrollAmount();
    layout =
        new ThreePartsLayoutWidget(
            this, ConfigLayout.HEADER_HEIGHT, ConfigLayout.BUTTON_BAR_HEIGHT);
    layout.addHeader(title, textRenderer);
    final int rowWidth = ConfigLayout.rowWidth(width);
    list =
        layout.addBody(
            new ConfigListWidget(
                client,
                width,
                height - ConfigLayout.HEADER_HEIGHT - ConfigLayout.BUTTON_BAR_HEIGHT,
                ConfigLayout.HEADER_HEIGHT,
                rowWidth));
    final Optional<Registry<?>> registry = registry();
    final Set<Identifier> ids = new TreeSet<>(chosen);
    registry.ifPresent(entries -> IdentifierListKind.choices(entries).forEach(ids::add));
    for (final Identifier id : ids) {
      final CyclingButtonWidget<Boolean> toggle =
          CyclingButtonWidget.onOffBuilder(chosen.contains(id))
              .omitKeyText()
              .build(
                  0,
                  0,
                  ConfigLayout.CONTROL_WIDTH,
                  ConfigLayout.CONTROL_HEIGHT,
                  name(registry, id),
                  (button, on) -> toggle(id, on));
      toggle.active = editable;
      list.add(
          new SettingRow(
              textRenderer,
              new SettingRow.Parts(
                  name(registry, id), Text.literal(id.toString()), Text.empty(), List.of()),
              toggle,
              () -> false,
              ConfigLayout.labelWidth(rowWidth),
              ConfigLayout.tooltipWidth(width),
              this::setTooltip));
    }
    final DirectionalLayoutWidget footer =
        layout.addFooter(DirectionalLayoutWidget.horizontal().spacing(ConfigLayout.BUTTON_GAP));
    final int buttonWidth = ConfigLayout.buttonWidth(width);
    footer.add(
        ButtonWidget.builder(ScreenTexts.CANCEL, button -> close()).width(buttonWidth).build());
    footer.add(
                ButtonWidget.builder(ScreenTexts.DONE, button -> finish())
                    .width(buttonWidth)
                    .build())
            .active =
        editable;
    layout.forEachChild(this::addDrawableChild);
    position();
    list.setScrollAmount(scroll);
  }

  @Override
  protected void initTabNavigation() {
    clearAndInit();
  }

  private void position() {
    layout.refreshPositions();
    list.position(width, layout);
  }

  private void toggle(final Identifier id, final boolean on) {
    if (on) {
      chosen.add(id);
    } else {
      chosen.remove(id);
    }
  }

  private void finish() {
    onDone.accept(IdentifierListKind.of(chosen));
    close();
  }

  @Override
  public void close() {
    client.setScreen(parent);
  }

  private Optional<Registry<?>> registry() {
    final IdentifierListKind kind = (IdentifierListKind) setting.kind();
    if (client.world != null) {
      final Optional<? extends Registry<?>> dynamic =
          client.world.getRegistryManager().getOptional(kind.registry());
      if (dynamic.isPresent()) {
        return Optional.of(dynamic.get());
      }
    }
    return Registries.REGISTRIES.getOrEmpty(kind.registry().getValue()).map(entries -> entries);
  }

  private static Text name(final Optional<Registry<?>> registry, final Identifier id) {
    final Object entry = registry.flatMap(entries -> entries.getOrEmpty(id)).orElse(null);
    return switch (entry) {
      case Item item -> item.getName();
      case Block block -> block.getName();
      case EntityType<?> type -> type.getName();
      case StatusEffect effect -> effect.getName();
      case null, default -> Text.literal(id.toString());
    };
  }
}
