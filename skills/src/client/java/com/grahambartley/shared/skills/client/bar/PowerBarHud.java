package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarSpace;
import com.grahambartley.shared.skills.client.api.PowerBarSpot;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Arm;

public final class PowerBarHud {

  private static Optional<ShownBar> shown = Optional.empty();

  private PowerBarHud() {}

  public static void register() {
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> shown = Optional.ofNullable(client.player).flatMap(ShownBar::of));
    HudRenderCallback.EVENT.register(PowerBarHud::render);
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    visible(client).ifPresent(bar -> draw(context, client, bar));
  }

  public static int subtitlesRight(final DrawContext context) {
    return subtitles(context).right();
  }

  public static int subtitlesBottom(final DrawContext context) {
    return subtitles(context).bottom();
  }

  private static SubtitleCorner subtitles(final DrawContext context) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final int width = context.getScaledWindowWidth();
    final int height = context.getScaledWindowHeight();
    return visible(client)
        .map(
            bar ->
                SubtitleCorner.beside(
                    spot(context, client, bar), bar.slots(), bar.pages() > 1, width, height))
        .orElseGet(() -> new SubtitleCorner(width, height));
  }

  private static Optional<ShownBar> visible(final MinecraftClient client) {
    return client.player == null || client.options.hudHidden || client.player.isSpectator()
        ? Optional.empty()
        : shown;
  }

  private static PowerBarSpot spot(
      final DrawContext context, final MinecraftClient client, final ShownBar bar) {
    return PowerBarLook.of(bar.page()).place().in(space(context, client, bar.slots()));
  }

  private static void draw(
      final DrawContext context, final MinecraftClient client, final ShownBar shown) {
    final int slots = shown.slots();
    final PowerBarLook look = PowerBarLook.of(shown.page());
    final PowerBarPainter painter =
        new PowerBarPainter(
            context, client.textRenderer, shown.page(), look, spot(context, client, shown));
    for (int slot = 0; slot < slots; slot++) {
      painter.slot(client.player, slot, shown.bar().get(slot));
    }
    if (shown.pages() > 1) {
      painter.pageSign(shown.number(), shown.pages());
    }
  }

  private static PowerBarSpace space(
      final DrawContext context, final MinecraftClient client, final int slots) {
    final boolean rightHanded = client.player.getMainArm() == Arm.RIGHT;
    return new PowerBarSpace(
        context.getScaledWindowWidth(),
        context.getScaledWindowHeight(),
        slots,
        !rightHanded && !client.player.getOffHandStack().isEmpty(),
        rightHanded && client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR);
  }
}
