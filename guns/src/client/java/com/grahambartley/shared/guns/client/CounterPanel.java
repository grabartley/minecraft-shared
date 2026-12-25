package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.reload.AmmoCount;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

record CounterPanel(
    DrawContext context, TextRenderer text, CounterPlace place, CounterTrack track, float delta) {

  static final String PREFIX = "hud.gb_guns.";
  static final int WIDTH = 56;
  static final int HEIGHT = 37;

  static final int WHITE = 0xFFFFFFFF;
  static final int QUIET = 0xFFC0C6D0;
  static final int RED = 0xFFFF5A4A;
  static final int UNLIT = 0x70000000;
  static final int EMPTY = 0x90FF5A4A;

  private static final int NUMBER_Y = 13;
  private static final int CAPACITY_Y = NUMBER_Y + 2;
  private static final int BAR_Y = 24;
  private static final int BAR_HEIGHT = 2;
  private static final int AMMO_Y = 28;
  private static final int SPACE = 3;

  private static final Style DIGITS = Style.EMPTY.withFont(Guns.id("counter"));

  record Prompt(KeyBinding key, Text label, int colour) {}

  record Segments(int count, int roundsEach, int width) {

    static final int GAP = 1;
    static final int NARROWEST = 2;

    static Segments of(final int capacity, final int width) {
      final int rounds = Math.max(1, capacity);
      final int most = (width + GAP) / (NARROWEST + GAP);
      final int each = Math.ceilDiv(rounds, most);
      return new Segments(Math.ceilDiv(rounds, each), each, width);
    }

    int start(final int segment) {
      return segment * (width + GAP) / count;
    }

    int end(final int segment) {
      return start(segment + 1) - GAP;
    }

    int lit(final int loaded) {
      return Math.min(count, Math.ceilDiv(Math.max(0, loaded), roundsEach));
    }
  }

  void draw(final AmmoCount count, final Text ammo, final Prompt prompt) {
    final float scale = place.scale(WIDTH);
    context.getMatrices().push();
    context
        .getMatrices()
        .translate(place.edge(), context.getScaledWindowHeight() - HEIGHT * scale, 0.0F);
    context.getMatrices().scale(scale, scale, 1.0F);
    final float seen = count.low() ? 1.0F : track.attention(delta);
    rounds(count, seen);
    bar(count, seen);
    carried(count, ammo, seen);
    if (!track.reloading() && prompt != null) {
      prompt(prompt);
    }
    context.getMatrices().pop();
  }

  private void rounds(final AmmoCount count, final float seen) {
    final Text loaded = Text.literal(Integer.toString(count.loaded())).setStyle(DIGITS);
    final Text capacity = Text.translatable(PREFIX + "capacity", count.capacity());
    final int number = text.getWidth(loaded);
    final int left = place.at(0, number + 1 + text.getWidth(capacity));
    final int colour = track.reloading() ? QUIET : count.low() ? RED : WHITE;
    context.getMatrices().push();
    context.getMatrices().translate(0.0F, -track.pop(delta), 0.0F);
    context.drawText(text, loaded, left, NUMBER_Y, faded(colour, seen), true);
    context.getMatrices().pop();
    context.drawText(text, capacity, left + number + 1, CAPACITY_Y, faded(QUIET, seen), true);
  }

  private void bar(final AmmoCount count, final float seen) {
    final Segments segments = Segments.of(count.capacity(), WIDTH);
    final int lit = segments.lit(count.loaded());
    final int spent = segments.lit(track.before());
    final int reloaded = Math.round(WIDTH * track.reloaded(delta));
    final int unlit = count.empty() && !track.reloading() ? EMPTY : UNLIT;
    for (int segment = 0; segment < segments.count(); segment++) {
      final int start = segments.start(segment);
      final int end = segments.end(segment);
      piece(start, end, faded(unlit, seen));
      if (track.reloading()) {
        piece(start, Math.min(end, reloaded), WHITE);
      } else if (segment < lit) {
        piece(start, end, faded(count.low() ? RED : WHITE, seen));
      } else if (segment < spent) {
        piece(start, end, faded(WHITE, track.pop(delta)));
      }
    }
  }

  private void piece(final int start, final int end, final int colour) {
    if (end > start) {
      final int left = place.at(start, end - start);
      context.fill(left, BAR_Y, left + end - start, BAR_Y + BAR_HEIGHT, colour);
    }
  }

  private static int faded(final int colour, final float share) {
    return ColorHelper.Argb.withAlpha(
        Math.round(ColorHelper.Argb.getAlpha(colour) * share), colour);
  }

  private void carried(final AmmoCount count, final Text ammo, final float seen) {
    final Text carried = Text.literal(count.endless() ? "∞ " : count.carried() + " ");
    final int colour = count.carried() == 0 && !count.endless() ? RED : WHITE;
    final int number = text.getWidth(carried);
    fitted(
        number + text.getWidth(ammo),
        AMMO_Y,
        () -> {
          context.drawText(text, carried, 0, 0, faded(colour, seen), true);
          context.drawText(text, ammo, number, 0, faded(QUIET, seen), true);
        });
  }

  private void prompt(final Prompt prompt) {
    final int cap = prompt.key() == null ? 0 : KeyCap.width(text, prompt.key()) + SPACE;
    fitted(
        cap + text.getWidth(prompt.label()),
        0,
        () -> {
          if (prompt.key() != null) {
            KeyCap.draw(context, text, prompt.key(), 0, 0);
          }
          context.drawText(text, prompt.label(), cap, 1, prompt.colour(), true);
        });
  }

  private void fitted(final int width, final int y, final Runnable drawn) {
    final float fit = CounterPlace.fit(width, place.width() / place.scale(WIDTH));
    context.getMatrices().push();
    context.getMatrices().translate(place.at(0, MathHelper.ceil(width * fit)), y, 0.0F);
    context.getMatrices().scale(fit, fit, 1.0F);
    drawn.run();
    context.getMatrices().pop();
  }
}
