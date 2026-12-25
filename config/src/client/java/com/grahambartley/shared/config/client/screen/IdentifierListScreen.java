package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.client.screen.IdentifierChoices.Choice;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.Positioner;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.client.gui.widget.ThreePartsLayoutWidget;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class IdentifierListScreen<T> extends Screen {

  private static final Text SEARCH =
      Text.translatable("gui.recipebook.search_hint").formatted(Formatting.ITALIC, Formatting.GRAY);

  private final Screen parent;
  private final IdentifierChoices<T> choices;
  private final boolean editable;
  private final Consumer<T> onDone;
  private final Map<Identifier, SettingRow> rows = new LinkedHashMap<>();
  private Optional<Registry<?>> registry = Optional.empty();
  private List<Identifier> ids;
  private String searched = "";
  private TextFieldWidget search;
  private ThreePartsLayoutWidget layout;
  private ConfigListWidget list;
  private SettingRow allowAll;
  private TextWidget message;
  private ButtonWidget done;

  public IdentifierListScreen(
      final Screen parent,
      final DeclaredSetting<T> setting,
      final T value,
      final boolean editable,
      final Consumer<T> onDone) {
    super(setting.label());
    this.parent = parent;
    this.choices = IdentifierChoices.of(setting, value);
    this.editable = editable;
    this.onDone = onDone;
  }

  @Override
  protected void init() {
    final double scroll = list == null ? 0.0D : list.getScrollAmount();
    registry = registry();
    final int footerHeight =
        choices.canAllowAll() ? ConfigLayout.footerHeight() : ConfigLayout.BUTTON_BAR_HEIGHT;
    layout = new ThreePartsLayoutWidget(this, ConfigLayout.SEARCH_HEADER_HEIGHT, footerHeight);
    header();
    list =
        layout.addBody(
            new ConfigListWidget(
                client,
                width,
                height - ConfigLayout.SEARCH_HEADER_HEIGHT - footerHeight,
                ConfigLayout.SEARCH_HEADER_HEIGHT,
                ConfigLayout.rowWidth(width)));
    if (ids == null) {
      ids = choices.rows(registry.stream().flatMap(IdentifierListKind::choices));
    }
    allowAll = choices.canAllowAll() ? allowAllRow() : null;
    fillRows();
    footer();
    layout.forEachChild(this::addDrawableChild);
    layout.refreshPositions();
    list.position(width, layout);
    filter();
    list.setScrollAmount(scroll);
    refresh();
  }

  private void fillRows() {
    rows.clear();
    ids.forEach(id -> rows.put(id, row(id)));
  }

  private void header() {
    final DirectionalLayoutWidget header =
        layout.addHeader(DirectionalLayoutWidget.vertical().spacing(ConfigLayout.SEARCH_GAP));
    header.getMainPositioner().alignHorizontalCenter();
    header.add(new TextWidget(title, textRenderer));
    search =
        header.add(
            new TextFieldWidget(
                textRenderer,
                ConfigLayout.searchWidth(width),
                ConfigLayout.CONTROL_HEIGHT,
                SEARCH));
    search.setMaxLength(ConfigWire.MAX_IDENTIFIER);
    search.setPlaceholder(SEARCH);
    search.setText(searched);
    search.setChangedListener(
        text -> {
          searched = text;
          filter();
          list.setScrollAmount(0.0D);
        });
  }

  @Override
  protected void setInitialFocus() {
    setInitialFocus(search);
  }

  private void filter() {
    final Stream<SettingRow> found =
        rows.entrySet().stream()
            .filter(row -> IdentifierChoices.matches(searched, name(row.getKey()), row.getKey()))
            .map(Map.Entry::getValue);
    list.show(Stream.concat(Stream.ofNullable(allowAll), found).toList());
  }

  private SettingRow allowAllRow() {
    final Text label = Text.translatable(Config.key("list.allow_all"));
    final Text description = Text.translatable(Config.key("list.allow_all.description"));
    final CyclingButtonWidget<Boolean> control =
        CyclingButtonWidget.onOffBuilder(choices.allowsAll())
            .omitKeyText()
            .build(
                0,
                0,
                ConfigLayout.CONTROL_WIDTH,
                ConfigLayout.CONTROL_HEIGHT,
                label,
                (button, all) -> {
                  choices.allowAll(all);
                  fillRows();
                  filter();
                  refresh();
                });
    control.active = editable && !ids.isEmpty();
    return settingRow(
        new SettingRow.Parts(label, Text.empty(), description, List.of(description)), control);
  }

  private SettingRow row(final Identifier id) {
    final CyclingButtonWidget<Choice> control =
        CyclingButtonWidget.builder(Choice::text)
            .values(choices.options())
            .initially(choices.get(id))
            .omitKeyText()
            .build(
                0,
                0,
                ConfigLayout.CONTROL_WIDTH,
                ConfigLayout.CONTROL_HEIGHT,
                name(id),
                (button, choice) -> {
                  choices.set(id, choice);
                  refresh();
                });
    control.active = editable && !choices.allowsAll();
    return settingRow(
        new SettingRow.Parts(name(id), Text.literal(id.toString()), Text.empty(), List.of()),
        control);
  }

  private SettingRow settingRow(final SettingRow.Parts parts, final ClickableWidget control) {
    return new SettingRow(
        textRenderer,
        parts,
        control,
        () -> false,
        ConfigLayout.labelWidth(ConfigLayout.rowWidth(width)),
        ConfigLayout.tooltipWidth(width),
        this::setTooltip);
  }

  private void footer() {
    final DirectionalLayoutWidget footer =
        layout.addFooter(DirectionalLayoutWidget.vertical().spacing(2));
    message =
        new TextWidget(
                ConfigLayout.messageWidth(width),
                ConfigLayout.MESSAGE_HEIGHT - 2,
                Text.empty(),
                textRenderer)
            .setTextColor(TextRows.RED);
    if (choices.canAllowAll()) {
      footer.add(message);
    }
    final DirectionalLayoutWidget buttons =
        footer.add(
            DirectionalLayoutWidget.horizontal().spacing(ConfigLayout.BUTTON_GAP),
            Positioner::alignHorizontalCenter);
    final int buttonWidth = ConfigLayout.buttonWidth(width);
    buttons.add(
        ButtonWidget.builder(ScreenTexts.CANCEL, button -> close()).width(buttonWidth).build());
    done =
        buttons.add(
            ButtonWidget.builder(ScreenTexts.DONE, button -> finish()).width(buttonWidth).build());
  }

  private void refresh() {
    final Optional<Text> problem = choices.problem();
    message.setMessage(problem.orElse(Text.empty()));
    done.active = editable && problem.isEmpty();
  }

  private void finish() {
    onDone.accept(choices.value());
    close();
  }

  @Override
  public void close() {
    client.setScreen(parent);
  }

  private Optional<Registry<?>> registry() {
    if (client.world != null) {
      final Optional<? extends Registry<?>> dynamic =
          client.world.getRegistryManager().getOptional(choices.registry());
      if (dynamic.isPresent()) {
        return Optional.of(dynamic.get());
      }
    }
    return Registries.REGISTRIES.getOrEmpty(choices.registry().getValue()).map(entries -> entries);
  }

  private Text name(final Identifier id) {
    final Object entry = registry.flatMap(entries -> entries.getOrEmpty(id)).orElse(null);
    return switch (entry) {
      case Item item -> item.getName();
      case Block block -> block.getName();
      case EntityType<?> type -> type.getName();
      case StatusEffect effect -> effect.getName();
      case null, default -> IdentifierChoices.name(choices.registry(), id);
    };
  }
}
