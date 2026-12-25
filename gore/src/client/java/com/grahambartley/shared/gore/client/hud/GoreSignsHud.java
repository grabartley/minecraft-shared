package com.grahambartley.shared.gore.client.hud;

import com.grahambartley.shared.gore.client.api.GoreSign;
import com.grahambartley.shared.gore.client.api.GoreSigns;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;

public final class GoreSignsHud {

  static final int X = 4;
  static final int TOP = 4;
  static final int ICON = 18;
  static final int GAP = 2;
  static final int TEXT_OFFSET_X = ICON + 4;
  static final int TEXT_OFFSET_Y = 5;
  static final int TEXT_COLOUR = 0xD8C8B0;

  private static volatile boolean handedOver;

  private GoreSignsHud() {}

  public static void handOver() {
    handedOver = true;
  }

  public static void register() {
    HudRenderCallback.EVENT.register(GoreSignsHud::render);
  }

  private static void render(final DrawContext context, final RenderTickCounter tickCounter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final ClientPlayerEntity player = client.player;
    if (player == null || client.options.hudHidden || handedOver) {
      return;
    }
    final List<GoreSign> signs = GoreSigns.of(player);
    for (int i = 0; i < signs.size(); i++) {
      final GoreSign sign = signs.get(i);
      final int y = y(i);
      context.drawGuiTexture(sign.sprite(), X, y, ICON, ICON);
      context.drawTextWithShadow(
          client.textRenderer, sign.text(), X + TEXT_OFFSET_X, y + TEXT_OFFSET_Y, TEXT_COLOUR);
    }
  }

  static int y(final int index) {
    return TOP + index * (ICON + GAP);
  }
}
