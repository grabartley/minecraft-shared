package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.client.api.SkillTab;
import com.grahambartley.shared.skills.client.bar.PageTurner;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

public record OpenTabs(List<SkillTab> tabs, Optional<Text> refusal) {

  private static final PageTurner LAST_USED = new PageTurner();
  private static final ScreenKey KEY = new ScreenKey();
  private static final Text CLOSED = Text.translatable("gb_skills.screen.closed");

  public static void register() {
    final KeyBinding key = SkillKeys.screen();
    worksOnTheScreen(key);
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.player == null) {
            forget();
          }
          boolean pressed = false;
          while (key.wasPressed()) {
            pressed = true;
          }
          if (KEY.takesEffect() && pressed && client.currentScreen == null) {
            show();
          }
        });
  }

  static void worksOnTheScreen(final KeyBinding key) {
    Controls.alsoWhen(key, Conditions.screen(SkillScreen.class));
  }

  public static boolean show() {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.player == null) {
      return false;
    }
    final OpenTabs open = of(client.player);
    final Optional<SkillTab> current = open.current();
    current.ifPresentOrElse(
        tab -> client.setScreen(new SkillScreen(tab)), () -> open.tell(client.player));
    return current.isPresent();
  }

  public static boolean show(final SkillPool pool) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.player == null) {
      return false;
    }
    final Optional<SkillTab> wanted =
        SkillTab.all().stream().filter(tab -> tab.pool() == pool).findFirst();
    final Optional<Text> refused = wanted.flatMap(tab -> refusal(client.player, tab));
    if (wanted.isEmpty() || refused.isPresent()) {
      client.player.sendMessage(refused.orElse(CLOSED), true);
      return false;
    }
    use(wanted.get());
    return show();
  }

  static OpenTabs of(final PlayerEntity player) {
    return of(SkillTab.all(), tab -> refusal(player, tab));
  }

  static OpenTabs of(final List<SkillTab> tabs, final Function<SkillTab, Optional<Text>> refusal) {
    final List<SkillTab> open = new ArrayList<>();
    Optional<Text> first = Optional.empty();
    for (final SkillTab tab : tabs) {
      final Optional<Text> refused = refusal.apply(tab);
      if (refused.isEmpty()) {
        open.add(tab);
      }
      first = first.or(() -> refused);
    }
    return new OpenTabs(List.copyOf(open), open.isEmpty() ? first : Optional.empty());
  }

  static void use(final SkillTab tab) {
    LAST_USED.used(tab.pool());
  }

  public static void keyDown(final int key, final int scanCode, final boolean repeat) {
    if (!SkillKeys.screen().matchesKey(key, scanCode)) {
      return;
    }
    if (repeat) {
      KEY.repeat();
    } else {
      KEY.press();
    }
  }

  static boolean keyTakesEffect() {
    return KEY.takesEffect();
  }

  static void forget() {
    LAST_USED.reset();
  }

  Optional<SkillTab> current() {
    return LAST_USED
        .current(tabs.stream().map(SkillTab::pool).toList())
        .flatMap(pool -> tabs.stream().filter(tab -> tab.pool() == pool).findFirst());
  }

  void tell(final PlayerEntity player) {
    refusal.ifPresent(text -> player.sendMessage(text, true));
  }

  private static Optional<Text> refusal(final PlayerEntity player, final SkillTab tab) {
    final Optional<Text> own = tab.refusal(player);
    if (own.isPresent()) {
      return own;
    }
    if (!tab.pool().isEnabled(player)) {
      return Optional.of(LearnRefusal.SWITCHED_OFF.text());
    }
    return TabView.bands(player, tab).isEmpty() ? Optional.of(CLOSED) : Optional.empty();
  }

  static final class ScreenKey {

    private boolean pressed;
    private boolean repeated;

    void press() {
      pressed = true;
    }

    void repeat() {
      repeated = true;
    }

    boolean takesEffect() {
      final boolean onlyHeld = repeated && !pressed;
      pressed = false;
      repeated = false;
      return !onlyHeld;
    }
  }
}
