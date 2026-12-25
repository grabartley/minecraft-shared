package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.client.ClientConfigs;
import com.grahambartley.shared.config.client.PendingEdits;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.edit.Problem;
import com.grahambartley.shared.config.network.ConfigEditPayload;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.EmptyWidget;
import net.minecraft.client.gui.widget.MultilineTextWidget;
import net.minecraft.client.gui.widget.ThreePartsLayoutWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ConfigScreen extends Screen {

  private final Screen parent;
  private final DeclaredSpec spec;
  private final ConfigDraft draft;
  private Access access = Access.NO_WORLD;
  private List<Problem> problems = List.of();
  private Text failure;
  private int pending = ConfigReplyPayload.UNKNOWN_REQUEST;
  private Runnable unlisten = () -> {};
  private ConfigListWidget list;
  private ThreePartsLayoutWidget layout;
  private EmptyWidget messageSlot;
  private MultilineTextWidget message;
  private ButtonWidget done;
  private ButtonWidget reset;
  private double scroll;

  public ConfigScreen(
      final DeclaredSpec spec, final List<DeclaredSpec> modules, final Screen parent) {
    super(Text.translatable(spec.titleKey()));
    this.parent = parent;
    this.spec = spec;
    this.draft =
        new ConfigDraft(spec, modules, ClientConfigs::values, SyncedConfigs.values(spec), false);
  }

  private boolean waiting() {
    return pending != ConfigReplyPayload.UNKNOWN_REQUEST;
  }

  @Override
  public void onDisplayed() {
    unlisten.run();
    unlisten = SyncedConfigs.listen(this::synced);
  }

  @Override
  protected void init() {
    draft.rebase(ClientConfigs::values, SyncedConfigs.values(spec));
    access = Access.of(client, spec);
    draft.worldEditable(access == Access.EDITABLE);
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
    addDrawableChild(message);
    position();
    list.setScrollAmount(scroll);
    refresh();
  }

  private void position() {
    layout.refreshPositions();
    list.position(width, layout);
  }

  private void rows() {
    final int rowWidth = ConfigLayout.rowWidth(width);
    final int labelWidth = ConfigLayout.labelWidth(rowWidth);
    final int tooltipWidth = ConfigLayout.tooltipWidth(width);
    final SettingControls controls =
        new SettingControls(textRenderer, draft, this::edited, this::openList);
    for (final ScreenLinks.Link link : ScreenLinks.of(spec)) {
      list.add(
          new SettingRow(
              textRenderer,
              new SettingRow.Parts(
                  link.label(), Text.empty(), link.description(), List.of(link.description())),
              ButtonWidget.builder(link.button(), button -> client.setScreen(link.open(this)))
                  .size(ConfigLayout.CONTROL_WIDTH, ConfigLayout.CONTROL_HEIGHT)
                  .build(),
              () -> false,
              labelWidth,
              tooltipWidth,
              this::setTooltip));
    }
    boolean noWorldShown = false;
    for (final DeclaredSection section : draft.sections()) {
      if (!section.client() && access == Access.NO_WORLD) {
        if (!noWorldShown) {
          list.add(
              new TextRows.Note(
                  textRenderer, Text.translatable(Config.key("screen.no_world")), rowWidth));
          noWorldShown = true;
        }
        continue;
      }
      final List<DeclaredSetting<?>> visible =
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
      if (!section.client() && access == Access.READ_ONLY) {
        list.add(new TextRows.Note(textRenderer, ConfigAccess.readOnlyReason(), rowWidth));
      }
      for (final DeclaredSetting<?> setting : visible) {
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

  private ClickableWidget control(
      final SettingControls controls, final DeclaredSetting<?> setting) {
    if (!setting.usesCustomRow()) {
      return controls.create(setting);
    }
    final ClickableWidget widget = CustomRows.create(setting, draft, this::edited);
    widget.active = widget.active && draft.editable(setting);
    return widget;
  }

  private static SettingRow.Parts parts(final DeclaredSetting<?> setting) {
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
    messageSlot =
        footer.add(new EmptyWidget(ConfigLayout.rowWidth(width), ConfigLayout.MESSAGE_HEIGHT - 2));
    message =
        new MultilineTextWidget(Text.empty(), textRenderer)
            .setMaxWidth(ConfigLayout.messageWidth(width))
            .setMaxRows(ConfigLayout.MAX_MESSAGE_LINES)
            .setCentered(true)
            .setTextColor(TextRows.RED);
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
    message.setPosition(
        (width - message.getWidth()) / 2,
        ConfigLayout.messageY(messageSlot.getY(), reset.getY(), message.getHeight()));
    done.active = problems.isEmpty() && !waiting();
    reset.active = !waiting();
  }

  private void resetDraft() {
    draft.reset();
    failure = null;
    clearAndInit();
  }

  private <T> void openList(final DeclaredSetting<T> setting) {
    client.setScreen(
        new IdentifierListScreen<>(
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
    final Optional<Text> refused = draft.saveClient(ClientConfigs::edit);
    draft.rebase(ClientConfigs::values, SyncedConfigs.values(spec));
    if (refused.isPresent()) {
      failure = refused.get();
      refresh();
      return;
    }
    final Map<DeclaredSetting<?>, Object> worldChanges = draft.worldChanges();
    if (worldChanges.isEmpty() || access != Access.EDITABLE) {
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

  enum Access {
    NO_WORLD,
    READ_ONLY,
    EDITABLE;

    static Access of(final boolean inSyncedWorld, final boolean canEdit) {
      if (!inSyncedWorld) {
        return NO_WORLD;
      }
      return canEdit ? EDITABLE : READ_ONLY;
    }

    static Access of(final MinecraftClient client, final DeclaredSpec spec) {
      final IntegratedServer server = client.getServer();
      final boolean inWorld =
          client.player != null && client.world != null && SyncedConfigs.synced(spec);
      return of(
          inWorld,
          inWorld
              && ConfigAccess.canEdit(
                  client.player.hasPermissionLevel(ConfigAccess.OPERATOR_LEVEL),
                  server != null && server.isHost(client.player.getGameProfile())));
    }
  }
}
