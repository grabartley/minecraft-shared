package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunEvents;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

final class RefusalLine {

  static final int TICKS = 80;
  static final int TOP = 4;
  static final int PADDING = 3;
  static final int WIDEST = 300;
  static final int LINE = 10;
  static final int BACK = 0xE0100010;
  static final int COLOUR = 0xFFFF7070;
  static final float Z = 500.0F;

  private static Text line = Text.empty();
  private static int left;

  private RefusalLine() {}

  static void register() {
    GunEvents.MOD_REFUSED.register(
        (player, gun, mod, reason) -> {
          if (player.getWorld().isClient()) {
            line = reason;
            left = TICKS;
          }
        });
    ScreenEvents.AFTER_INIT.register(
        (client, screen, width, height) -> {
          if (screen instanceof HandledScreen<?>) {
            ScreenEvents.afterRender(screen)
                .register((drawn, context, mouseX, mouseY, delta) -> draw(client, context));
          }
        });
  }

  static void tick(final MinecraftClient client) {
    left = client.currentScreen instanceof HandledScreen<?> ? Math.max(0, left - 1) : 0;
  }

  private static void draw(final MinecraftClient client, final DrawContext context) {
    if (left == 0) {
      return;
    }
    final TextRenderer text = client.textRenderer;
    final int most = Math.min(WIDEST, context.getScaledWindowWidth() - 4 * PADDING);
    final List<OrderedText> lines = text.wrapLines(line, most);
    final int width = lines.stream().mapToInt(text::getWidth).max().orElse(0);
    final int centre = context.getScaledWindowWidth() / 2;
    context.getMatrices().push();
    context.getMatrices().translate(0.0F, 0.0F, Z);
    context.fill(
        centre - width / 2 - PADDING,
        TOP - PADDING,
        centre + width / 2 + PADDING,
        TOP + lines.size() * LINE + PADDING - 1,
        BACK);
    for (int index = 0; index < lines.size(); index++) {
      context.drawCenteredTextWithShadow(
          text, lines.get(index), centre, TOP + index * LINE, COLOUR);
    }
    context.getMatrices().pop();
  }
}
