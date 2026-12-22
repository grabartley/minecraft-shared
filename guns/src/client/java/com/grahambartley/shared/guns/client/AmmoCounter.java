package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.ReloadStepPayload;
import com.grahambartley.shared.guns.reload.AmmoCount;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

final class AmmoCounter {

  static final String PREFIX = "hud.gb_guns.";
  static final int NORMAL = 0xFFFFFFFF;
  static final int QUIET = 0xFFC8C8C8;
  static final int LOW = 0xFFFF5555;
  static final int BAR_BACK = 0x90000000;
  static final int BIG = 2;
  static final int LINE = 9;
  static final int SMALL_GAP = 3;
  static final int BAR_HEIGHT = 2;
  static final int HEIGHT = 41;
  static final int NAME_Y = 23;
  static final int CARRIED_Y = NAME_Y + LINE;
  static final int BAR_Y = 19;
  static final int BAR_WIDTH = 60;
  static final float POP = 0.25F;

  private record Shown(AmmoCount count, boolean keyReloads, boolean heldReloads) {}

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
                hand, new Shown(count.get(), keyReloads(player, hand), heldReloads(player, hand)));
            track.tick(held(player, hand), count.get().loaded());
          }
        });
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

  private static boolean heldReloads(final ClientPlayerEntity player, final Hand hand) {
    return hand == Hand.OFF_HAND || !HeldGuns.dual(player);
  }

  static boolean showsOnRight() {
    final MinecraftClient client = MinecraftClient.getInstance();
    return visible(client)
        && SHOWN.keySet().stream().anyMatch(hand -> onRight(client.player, hand));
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
    final boolean indicator =
        client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR;
    final float delta = counter.getTickDelta(false);
    SHOWN.forEach(
        (hand, shown) ->
            draw(
                context,
                client.textRenderer,
                CounterPlace.of(
                    context.getScaledWindowWidth(),
                    onRight(client.player, hand),
                    hand == Hand.MAIN_HAND,
                    indicator),
                shown,
                TRACKS.get(hand),
                delta));
  }

  private static void draw(
      final DrawContext context,
      final TextRenderer text,
      final CounterPlace place,
      final Shown shown,
      final CounterTrack track,
      final float delta) {
    final AmmoCount count = shown.count();
    final boolean reloading = track.reloading();
    final int top = context.getScaledWindowHeight() - HEIGHT;
    final int colour = count.low() ? LOW : NORMAL;
    final Text loaded = Text.literal(Integer.toString(count.loaded()));
    final Text capacity = Text.translatable(PREFIX + "capacity", count.capacity());
    final Text status = status(shown, reloading);
    final int number = text.getWidth(loaded) * BIG;
    final float space = place.width() - number - SMALL_GAP;
    final float statusScale = CounterPlace.fit(text.getWidth(status), space);
    final float capacityScale = CounterPlace.fit(text.getWidth(capacity), space);
    final int beside =
        (int)
            Math.ceil(
                Math.max(
                    text.getWidth(status) * statusScale, text.getWidth(capacity) * capacityScale));
    final int left = place.left(number + SMALL_GAP + beside);
    final float pop = POP * track.pop(delta);
    write(
        context,
        text,
        loaded,
        left - number * pop / 2.0F,
        top - LINE * pop,
        BIG + BIG * pop,
        colour);
    final float right = left + number + SMALL_GAP;
    write(context, text, status, right, top, statusScale, reloading ? NORMAL : LOW);
    write(context, text, capacity, right, top + LINE, capacityScale, colour);
    if (reloading) {
      final int width = Math.min(BAR_WIDTH, place.width());
      final int barLeft = place.left(width);
      final int barTop = top + BAR_Y;
      context.fill(barLeft, barTop, barLeft + width, barTop + BAR_HEIGHT, BAR_BACK);
      context.fill(
          barLeft,
          barTop,
          barLeft + Math.round(width * track.reloaded(delta)),
          barTop + BAR_HEIGHT,
          NORMAL);
    }
    line(context, text, place, count.type().getName(), top + NAME_Y, QUIET);
    line(
        context,
        text,
        place,
        Text.translatable(PREFIX + "carried", count.endless() ? "∞" : count.carried()),
        top + CARRIED_Y,
        count.carried() == 0 && !count.endless() ? LOW : QUIET);
  }

  private static Text status(final Shown shown, final boolean reloading) {
    if (reloading) {
      return Text.translatable(PREFIX + "reloading");
    }
    if (shown.count().empty()) {
      if (shown.keyReloads() && ReloadKey.bound()) {
        return Text.translatable(PREFIX + "reload", ReloadKey.name());
      }
      return shown.heldReloads()
          ? Text.translatable(PREFIX + "reload_held", Text.keybind(GunKeyNames.USE))
          : Text.translatable(PREFIX + "empty");
    }
    return shown.count().low() ? Text.translatable(PREFIX + "low") : Text.empty();
  }

  private static void line(
      final DrawContext context,
      final TextRenderer text,
      final CounterPlace place,
      final Text line,
      final int y,
      final int colour) {
    final int width = text.getWidth(line);
    final float scale = CounterPlace.fit(width, place.width());
    write(context, text, line, place.left((int) Math.ceil(width * scale)), y, scale, colour);
  }

  private static void write(
      final DrawContext context,
      final TextRenderer text,
      final Text line,
      final float x,
      final float y,
      final float scale,
      final int colour) {
    context.getMatrices().push();
    context.getMatrices().translate(x, y, 0.0F);
    context.getMatrices().scale(scale, scale, 1.0F);
    context.drawTextWithShadow(text, line, 0, 0, colour);
    context.getMatrices().pop();
  }
}
