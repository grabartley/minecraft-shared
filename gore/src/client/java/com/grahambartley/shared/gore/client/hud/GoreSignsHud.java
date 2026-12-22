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
      final int y = HudSigns.y(i);
      context.drawGuiTexture(sign.sprite(), HudSigns.X, y, HudSigns.ICON, HudSigns.ICON);
      context.drawTextWithShadow(
          client.textRenderer,
          sign.text(),
          HudSigns.X + HudSigns.TEXT_OFFSET_X,
          y + HudSigns.TEXT_OFFSET_Y,
          TEXT_COLOUR);
    }
  }
}
