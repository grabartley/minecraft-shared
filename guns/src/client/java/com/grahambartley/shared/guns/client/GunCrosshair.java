package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.client.mixin.GameRendererAccessor;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.PelletCone;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

public final class GunCrosshair {

  static final Identifier BAR = Guns.id("crosshair/bar");
  static final int LENGTH = 4;

  private GunCrosshair() {}

  public static boolean render(
      final MinecraftClient client, final DrawContext context, final RenderTickCounter counter) {
    if (!GunInput.controls(client)
        || !client.options.getPerspective().isFirstPerson()
        || client.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR
        || client.getDebugHud().shouldShowDebugHud()) {
      return false;
    }
    if (ClientAim.share() > 0.0) {
      return true;
    }
    final Optional<ResolvedGun> gun = HeldGuns.main(client.player);
    if (gun.isEmpty()) {
      return false;
    }
    final double fov =
        ((GameRendererAccessor) client.gameRenderer)
            .gbGuns$getFov(client.gameRenderer.getCamera(), counter.getTickDelta(true), true);
    final int gap =
        CrosshairGap.pixels(angle(client, gun.get()), fov, context.getScaledWindowHeight());
    final int x = context.getScaledWindowWidth() / 2;
    final int y = context.getScaledWindowHeight() / 2;
    RenderSystem.enableBlend();
    RenderSystem.blendFuncSeparate(
        GlStateManager.SrcFactor.ONE_MINUS_DST_COLOR,
        GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR,
        GlStateManager.SrcFactor.ONE,
        GlStateManager.DstFactor.ZERO);
    context.drawGuiTexture(BAR, x, y, 1, 1);
    context.drawGuiTexture(BAR, x - gap - LENGTH, y, LENGTH, 1);
    context.drawGuiTexture(BAR, x + gap + 1, y, LENGTH, 1);
    context.drawGuiTexture(BAR, x, y - gap - LENGTH, 1, LENGTH);
    context.drawGuiTexture(BAR, x, y + gap + 1, 1, LENGTH);
    RenderSystem.defaultBlendFunc();
    RenderSystem.disableBlend();
    return true;
  }

  private static double angle(final MinecraftClient client, final ResolvedGun gun) {
    final double spread = Unsteadiness.spread(client.player, gun.stats(), 0.0);
    return gun.stats().integer(GunStat.PELLETS) > 1
        ? PelletCone.halfAngle(gun.stats().get(GunStat.CONE), spread)
        : spread;
  }
}
