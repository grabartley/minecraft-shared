package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarSpace;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Arm;

public final class PowerBarHud {

  private PowerBarHud() {}

  public static void register() {
    HudRenderCallback.EVENT.register(PowerBarHud::render);
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final ClientPlayerEntity player = client.player;
    if (player == null || client.options.hudHidden || player.isSpectator()) {
      return;
    }
    final List<SkillPool> pages = PlayerPowers.pages(player);
    PowerKeys.page(pages).ifPresent(page -> draw(context, client, player, pages, page));
  }

  private static void draw(
      final DrawContext context,
      final MinecraftClient client,
      final ClientPlayerEntity player,
      final List<SkillPool> pages,
      final SkillPool page) {
    final PowerBar bar = PlayerPowers.bar(player, page);
    final int slots = shownSlots(bar);
    if (slots == 0) {
      return;
    }
    final PowerBarLook look = PowerBarLook.of(page);
    final PowerBarPainter painter =
        new PowerBarPainter(
            context, client.textRenderer, look, look.place().in(space(context, client, slots)));
    for (int slot = 0; slot < slots; slot++) {
      painter.slot(player, slot, bar.get(slot));
    }
    if (pages.size() > 1) {
      painter.pageSign(pages.indexOf(page) + 1, pages.size());
    }
  }

  static int shownSlots(final PowerBar bar) {
    return IntStream.range(0, PowerBar.SLOTS)
        .filter(slot -> bar.get(slot).isPresent())
        .map(slot -> slot + 1)
        .max()
        .orElse(0);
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
