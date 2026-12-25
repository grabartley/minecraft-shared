package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.reload.AmmoCount;
import com.grahambartley.shared.guns.reload.Reloader;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;

final class AmmoCounter {

  private record Shown(
      AmmoCount count, Text ammo, boolean mayReload, boolean keyReloads, boolean heldReloads) {}

  enum Status {
    READY,
    LOW,
    PRESS_RELOAD,
    HOLD_USE,
    EMPTY;

    static Status of(
        final boolean empty,
        final boolean low,
        final boolean mayReload,
        final boolean keyReloads,
        final boolean useReloads) {
      if (!empty) {
        return low ? LOW : READY;
      }
      if (!mayReload) {
        return EMPTY;
      }
      if (keyReloads) {
        return PRESS_RELOAD;
      }
      return useReloads ? HOLD_USE : EMPTY;
    }
  }

  private static final Map<Hand, Shown> SHOWN = new EnumMap<>(Hand.class);
  private static final Map<Hand, CounterTrack> TRACKS =
      new EnumMap<>(Map.of(Hand.MAIN_HAND, new CounterTrack(), Hand.OFF_HAND, new CounterTrack()));

  private AmmoCounter() {}

  static void register() {
    HudRenderCallback.EVENT.register(AmmoCounter::render);
  }

  static void reset() {
    SHOWN.clear();
    TRACKS.values().forEach(CounterTrack::reset);
  }

  static void reload(final ClientPlayerEntity player, final ReloadStepPayload payload) {
    TRACKS.forEach(
        (hand, track) -> {
          if (player == null || payload.ended() || payload.hand() != hand) {
            track.endReload();
          } else {
            track.step(held(player, hand), payload.stepsLeft(), payload.ticks());
          }
        });
  }

  static void tick(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    if (player == null) {
      reset();
      return;
    }
    TRACKS.forEach(
        (hand, track) -> {
          final Optional<AmmoCount> count = AmmoCount.of(player, hand);
          if (count.isEmpty()) {
            SHOWN.remove(hand);
            track.reset();
          } else {
            SHOWN.put(
                hand,
                new Shown(
                    count.get(),
                    ammo(count.get()),
                    Reloader.mayReload(player, player.getStackInHand(hand)),
                    keyReloads(player, hand),
                    HeldGuns.useReaches(player, hand)));
            track.tick(held(player, hand), count.get().loaded(), count.get().carried());
          }
        });
  }

  private static Text ammo(final AmmoCount count) {
    return CountedName.of(
        count.type().getName(), count.endless() ? CountedName.ENDLESS : count.carried());
  }

  private static CounterTrack.Held held(final ClientPlayerEntity player, final Hand hand) {
    return new CounterTrack.Held(
        player.getStackInHand(hand).getItem(),
        hand == Hand.MAIN_HAND
            ? player.getInventory().selectedSlot
            : PlayerInventory.OFF_HAND_SLOT);
  }

  private static boolean keyReloads(final ClientPlayerEntity player, final Hand hand) {
    return ResolvedGun.of(player, hand, player.getStackInHand(hand))
        .map(gun -> gun.stats().flag(GunStat.KEY_RELOADS))
        .orElse(false);
  }

  static List<CounterPlace> places() {
    final MinecraftClient client = MinecraftClient.getInstance();
    return visible(client)
        ? SHOWN.keySet().stream().map(hand -> place(client, hand)).toList()
        : List.of();
  }

  private static CounterPlace place(final MinecraftClient client, final Hand hand) {
    return CounterPlace.of(
        client.getWindow().getScaledWidth(),
        onRight(client.player, hand),
        hand == Hand.MAIN_HAND,
        client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR);
  }

  private static boolean visible(final MinecraftClient client) {
    return client.player != null && !client.options.hudHidden && !client.player.isSpectator();
  }

  private static boolean onRight(final ClientPlayerEntity player, final Hand hand) {
    return CounterPlace.onRight(player.getMainArm() == Arm.RIGHT, hand == Hand.MAIN_HAND);
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (!visible(client)) {
      return;
    }
    final float delta = counter.getTickDelta(false);
    SHOWN.forEach(
        (hand, shown) ->
            new CounterPanel(
                    context, client.textRenderer, place(client, hand), TRACKS.get(hand), delta)
                .draw(shown.count(), shown.ammo(), prompt(shown, client.options.useKey)));
  }

  @Nullable
  private static CounterPanel.Prompt prompt(final Shown shown, final KeyBinding use) {
    return switch (Status.of(
        shown.count().empty(),
        shown.count().low(),
        shown.mayReload(),
        shown.keyReloads() && !GunKeys.reload().isUnbound(),
        shown.heldReloads())) {
      case READY -> null;
      case LOW -> new CounterPanel.Prompt(null, label("low"), CounterPanel.RED);
      case PRESS_RELOAD ->
          new CounterPanel.Prompt(GunKeys.reload(), label("reload"), CounterPanel.WHITE);
      case HOLD_USE -> new CounterPanel.Prompt(use, label("reload_held"), CounterPanel.WHITE);
      case EMPTY -> new CounterPanel.Prompt(null, label("empty"), CounterPanel.RED);
    };
  }

  private static Text label(final String key) {
    return Text.translatable(CounterPanel.PREFIX + key);
  }
}
