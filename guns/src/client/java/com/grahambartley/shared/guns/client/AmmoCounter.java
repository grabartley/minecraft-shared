package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunKeyNames;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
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
import net.minecraft.item.Item;
import net.minecraft.item.Items;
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
  static final int POP_TICKS = 4;
  static final float POP = 0.25F;

  private static final class Shown {
    private AmmoCount count;
    private boolean keyReloads;
    private int pop;
  }

  private static final Map<Hand, Shown> SHOWN = new EnumMap<>(Hand.class);
  private static final ReloadBar BAR = new ReloadBar();

  private static Hand barHand = Hand.MAIN_HAND;
  private static Item barGun = Items.AIR;
  private static int barSlot;

  private AmmoCounter() {}

  static void register() {
    HudRenderCallback.EVENT.register(AmmoCounter::render);
  }

  static void reset() {
    SHOWN.clear();
    BAR.end();
  }

  static void reload(final ClientPlayerEntity player, final ReloadStepPayload payload) {
    if (player == null || payload.ended()) {
      BAR.end();
      return;
    }
    if (payload.hand() != barHand) {
      BAR.end();
    }
    barHand = payload.hand();
    barGun = player.getStackInHand(barHand).getItem();
    barSlot = player.getInventory().selectedSlot;
    BAR.step(payload.stepsLeft(), payload.ticks());
  }

  static void tick(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    if (player == null) {
      reset();
      return;
    }
    BAR.tick();
    if (!player.getStackInHand(barHand).isOf(barGun)
        || player.getInventory().selectedSlot != barSlot) {
      BAR.end();
    }
    for (final Hand hand : Hand.values()) {
      final Optional<AmmoCount> count = AmmoCount.of(player, hand);
      if (count.isEmpty()) {
        SHOWN.remove(hand);
      } else {
        update(player, hand, count.get());
      }
    }
  }

  private static void update(
      final ClientPlayerEntity player, final Hand hand, final AmmoCount count) {
    final Shown shown = SHOWN.computeIfAbsent(hand, created -> new Shown());
    if (shown.count != null && shown.count.loaded() != count.loaded()) {
      shown.pop = POP_TICKS;
    } else if (shown.pop > 0) {
      shown.pop--;
    }
    shown.count = count;
    shown.keyReloads =
        ResolvedGun.of(player, hand, player.getStackInHand(hand))
            .map(gun -> gun.stats().flag(GunStat.KEY_RELOADS))
            .orElse(false);
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final ClientPlayerEntity player = client.player;
    if (player == null || client.options.hudHidden || player.isSpectator()) {
      return;
    }
    final boolean indicator =
        client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR;
    final float delta = counter.getTickDelta(false);
    SHOWN.forEach(
        (hand, shown) -> {
          final boolean main = hand == Hand.MAIN_HAND;
          final boolean right = (player.getMainArm() == Arm.RIGHT) == main;
          draw(
              context,
              client.textRenderer,
              CounterPlace.of(context.getScaledWindowWidth(), right, main, indicator),
              shown,
              BAR.active() && barHand == hand,
              delta);
        });
  }

  private static void draw(
      final DrawContext context,
      final TextRenderer text,
      final CounterPlace place,
      final Shown shown,
      final boolean reloading,
      final float delta) {
    final AmmoCount count = shown.count;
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
    final float pop = POP * Math.max(0.0F, shown.pop - delta) / POP_TICKS;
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
          barLeft + Math.round(width * BAR.share(delta)),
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
    if (shown.count.empty()) {
      return shown.keyReloads && ReloadKey.bound()
          ? Text.translatable(PREFIX + "reload", ReloadKey.name())
          : Text.translatable(PREFIX + "reload_held", Text.keybind(GunKeyNames.USE));
    }
    return shown.count.low() ? Text.translatable(PREFIX + "low") : Text.empty();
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
