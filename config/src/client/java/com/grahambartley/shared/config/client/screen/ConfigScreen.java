package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.client.ClientConfigs;
import com.grahambartley.shared.config.client.PendingEdits;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.edit.Problem;
import com.grahambartley.shared.config.network.ConfigEditPayload;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.ConfigSection;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.client.gui.widget.ThreePartsLayoutWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class ConfigScreen extends Screen {

  private final Screen parent;
  private final ConfigSpec spec;
  private final ConfigDraft draft;
  private ScreenAccess access = ScreenAccess.NO_WORLD;
  private List<Problem> problems = List.of();
  private Text failure;
  private int pending = ConfigReplyPayload.UNKNOWN_REQUEST;
  private Runnable unlisten = () -> {};
  private boolean shownAgain;
  private ConfigListWidget list;
  private ThreePartsLayoutWidget layout;
  private TextWidget message;
  private ButtonWidget done;
  private ButtonWidget reset;
  private double scroll;

  public ConfigScreen(final ConfigSpec spec, final Screen parent) {
    super(Text.translatable(spec.titleKey()));
    this.parent = parent;
    this.spec = spec;
    this.draft =
        new ConfigDraft(spec, ClientConfigs.values(spec), SyncedConfigs.values(spec), false);
  }

  public static Screen create(final ConfigSpec spec, final Screen parent) {
    return new ConfigScreen(spec, parent);
  }

  private boolean waiting() {
    return pending != ConfigReplyPayload.UNKNOWN_REQUEST;
  }

  @Override
  public void onDisplayed() {
    unlisten.run();
    unlisten = SyncedConfigs.listen(this::synced);
    shownAgain = layout != null;
  }

  @Override
  protected void init() {
    draft.rebase(ClientConfigs.values(spec), SyncedConfigs.values(spec));
    access = ScreenAccess.of(client, spec);
    draft.worldEditable(access == ScreenAccess.EDITABLE);
    if (list != null) {
      scroll = list.getScrollAmount();
    }
    layout =
        new ThreePartsLayoutWidget(this, ConfigLayout.HEADER_HEIGHT, ConfigLayout.footerHeight());
    layout.addHeader(title, textRenderer);
    list =
        layout.addBody(
            new ConfigListWidget(
                client,
                width,
                ConfigLayout.bodyHeight(height),
                ConfigLayout.HEADER_HEIGHT,
                ConfigLayout.rowWidth(width)));
    rows();
    footer();
    layout.forEachChild(this::addDrawableChild);
    initTabNavigation();
    list.setScrollAmount(scroll);
    refresh();
  }

  @Override
  protected void initTabNavigation() {
    if (shownAgain) {
      shownAgain = false;
      clearAndInit();
      return;
    }
    if (layout != null) {
      layout.refreshPositions();
      list.position(width, layout);
    }
  }

  private void rows() {
    final int rowWidth = ConfigLayout.rowWidth(width);
    final int labelWidth = ConfigLayout.labelWidth(rowWidth);
    final int tooltipWidth = ConfigLayout.tooltipWidth(width);
    final SettingControls controls =
        new SettingControls(textRenderer, draft, this::edited, this::openList);
    boolean noWorldShown = false;
    for (final ConfigSection section : spec.sections()) {
      if (!section.client() && access == ScreenAccess.NO_WORLD) {
        if (!noWorldShown) {
          list.add(
              new TextRows.Note(
                  textRenderer, Text.translatable(Config.key("screen.no_world")), rowWidth));
          noWorldShown = true;
        }
        continue;
      }
      final List<Setting<?>> visible =
          section.settings().stream().filter(setting -> !setting.isHidden()).toList();
      if (visible.isEmpty()) {
        continue;
      }
      list.add(
          new TextRows.Heading(
              textRenderer,
              Text.translatable(section.titleKey()),
              Text.translatable(section.descriptionKey()),
              rowWidth,
              tooltipWidth,
              this::setTooltip));
      if (!section.client() && access == ScreenAccess.READ_ONLY) {
        list.add(new TextRows.Note(textRenderer, ConfigAccess.readOnlyReason(), rowWidth));
      }
      for (final Setting<?> setting : visible) {
        list.add(
            new SettingRow(
                textRenderer,
                parts(setting),
                control(controls, setting),
                () -> problems.stream().anyMatch(problem -> problem.setting() == setting),
                labelWidth,
                tooltipWidth,
                this::setTooltip));
      }
    }
  }

  private ClickableWidget control(final SettingControls controls, final Setting<?> setting) {
    if (!setting.usesCustomRow()) {
      return controls.create(setting);
    }
    final ClickableWidget widget =
        CustomRows.factory(setting)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Setting '" + setting.id() + "' has no custom row factory registered"))
            .create(draft, this::edited);
    widget.active = widget.active && draft.editable(setting);
    return widget;
  }

  private static SettingRow.Parts parts(final Setting<?> setting) {
    final List<Text> tooltip = new ArrayList<>();
    tooltip.add(setting.description());
    if (setting.needsRestart()) {
      tooltip.add(Text.translatable(Config.key("restart_required")).formatted(Formatting.GOLD));
    }
    return new SettingRow.Parts(setting.label(), setting.hint(), setting.description(), tooltip);
  }

  private void footer() {
    final DirectionalLayoutWidget footer =
        layout.addFooter(DirectionalLayoutWidget.vertical().spacing(2));
    message =
        footer.add(
            new TextWidget(
                ConfigLayout.rowWidth(width),
                ConfigLayout.MESSAGE_HEIGHT - 2,
                Text.empty(),
                textRenderer),
            positioner -> positioner.alignHorizontalCenter());
    final DirectionalLayoutWidget buttons =
        footer.add(DirectionalLayoutWidget.horizontal().spacing(ConfigLayout.BUTTON_GAP));
    final int buttonWidth = ConfigLayout.buttonWidth(width);
    reset =
        buttons.add(
            ButtonWidget.builder(
                    Text.translatable(Config.key("screen.reset")), button -> resetDraft())
                .width(buttonWidth)
                .build());
    buttons.add(
        ButtonWidget.builder(ScreenTexts.CANCEL, button -> close()).width(buttonWidth).build());
    done =
        buttons.add(
            ButtonWidget.builder(ScreenTexts.DONE, button -> done()).width(buttonWidth).build());
  }

  private void edited() {
    failure = null;
    refresh();
  }

  private void refresh() {
    problems = draft.problems();
    final Optional<Text> shown =
        problems.isEmpty()
            ? Optional.ofNullable(failure)
            : Optional.of(problems.getFirst().message());
    message.setMessage(shown.orElse(Text.empty()));
    message.setTextColor(TextRows.RED);
    done.active = problems.isEmpty() && !waiting();
    reset.active = !waiting();
  }

  private void resetDraft() {
    draft.reset();
    failure = null;
    clearAndInit();
  }

  private void openList(final Setting<List<Identifier>> setting) {
    client.setScreen(
        new IdentifierListScreen(
            this,
            setting,
            draft.get(setting),
            draft.editable(setting),
            chosen -> {
              draft.set(setting, chosen);
              failure = null;
            }));
  }

  private void synced(final String modId) {
    if (!modId.isEmpty() && !modId.equals(spec.modId())) {
      return;
    }
    if (client != null && client.currentScreen == this) {
      clearAndInit();
    }
  }

  private void done() {
    if (!problems.isEmpty() || waiting()) {
      return;
    }
    final Map<Setting<?>, Object> clientChanges = draft.clientChanges();
    if (!clientChanges.isEmpty()) {
      final EditOutcome outcome = ClientConfigs.edit(spec, clientChanges);
      if (outcome instanceof EditOutcome.Rejected rejected) {
        failure = rejected.reason();
        refresh();
        return;
      }
      draft.rebase(ClientConfigs.values(spec), SyncedConfigs.values(spec));
    }
    final Map<Setting<?>, Object> worldChanges = draft.worldChanges();
    if (worldChanges.isEmpty() || access != ScreenAccess.EDITABLE) {
      close();
      return;
    }
    pending = PendingEdits.await(this::replied);
    ClientPlayNetworking.send(
        ConfigEditPayload.of(
            new WireBatch(spec.modId(), pending, false, WireValues.of(worldChanges))));
    refresh();
  }

  private void replied(final ConfigReplyPayload reply) {
    pending = ConfigReplyPayload.UNKNOWN_REQUEST;
    if (reply.accepted()) {
      if (client != null && client.currentScreen == this) {
        close();
      }
      return;
    }
    failure = reply.refusal().orElse(Text.empty());
    if (client != null && client.currentScreen == this) {
      refresh();
    }
  }

  @Override
  public void close() {
    client.setScreen(parent);
  }

  @Override
  public void removed() {
    unlisten.run();
    unlisten = () -> {};
    if (waiting()) {
      PendingEdits.forget(pending);
      pending = ConfigReplyPayload.UNKNOWN_REQUEST;
    }
  }
}
