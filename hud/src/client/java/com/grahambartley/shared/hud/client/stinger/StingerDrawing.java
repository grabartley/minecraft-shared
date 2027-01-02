package com.grahambartley.shared.hud.client.stinger;

import com.grahambartley.shared.hud.client.api.Ribbon;
import com.grahambartley.shared.hud.client.api.Stinger;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

record StingerDrawing(DrawContext context, TextRenderer font, StingerMotion motion) {

  private static final int MIN_VISIBLE_ALPHA = 8;
  private static final int RGB = 0xFFFFFF;
  private static final float ITEM_MODEL_SIZE = 16.0F;

  void draw(final int bossBars) {
    final Stinger stinger = motion.stinger();
    final StingerLayout layout =
        new StingerLayout(
            context.getScaledWindowWidth(),
            context.getScaledWindowHeight(),
            bossBars,
            stinger.ribbon().map(ribbon -> widthOf(ribbon, 1.0)).orElse(0));
    final MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(0.0F, layout.top(), 0.0F);
    matrices.scale(layout.scale(), layout.scale(), 1.0F);
    RenderSystem.enableBlend();
    RenderSystem.defaultBlendFunc();
    fade();
    drawLayers(stinger.underRibbon(), layout.middle());
    stinger.ribbon().ifPresent(ribbon -> drawRibbon(ribbon, layout.middle()));
    drawLayers(stinger.overRibbon(), layout.middle());
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    drawItems(layout);
    RenderSystem.disableBlend();
    matrices.pop();
  }

  private void fade() {
    context.setShaderColor(1.0F, 1.0F, 1.0F, (float) motion.opacity());
  }

  private void drawLayers(final List<Stinger.Layer> layers, final int middle) {
    layers.stream()
        .filter(motion::shows)
        .forEach(
            layer ->
                layer
                    .strip()
                    .draw(
                        context,
                        middle,
                        StingerLayout.PICTURE_MIDDLE,
                        motion.seconds() - layer.from()));
  }

  private int widthOf(final Ribbon ribbon, final double open) {
    return StingerLayout.ribbonWidth(font.getWidth(ribbon.text()), open);
  }

  private void drawRibbon(final Ribbon ribbon, final int middle) {
    final double open = motion.ribbonOpen(ribbon);
    if (open <= 0.0) {
      return;
    }
    final int width = widthOf(ribbon, open);
    context.drawGuiTexture(
        ribbon.sprite(),
        middle - width / 2,
        StingerLayout.RIBBON_TOP,
        width,
        StingerLayout.RIBBON_HEIGHT);
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    final int alpha = (int) Math.round(motion.textOpacity(ribbon) * 255.0);
    if (alpha >= MIN_VISIBLE_ALPHA) {
      context.drawText(
          font,
          ribbon.text(),
          middle - font.getWidth(ribbon.text()) / 2,
          StingerLayout.TEXT_TOP,
          alpha << 24 | ribbon.textColour() & RGB,
          true);
    }
    RenderSystem.enableBlend();
    fade();
  }

  private void drawItems(final StingerLayout layout) {
    final float shown = (float) motion.itemScale();
    if (shown <= 0.0F) {
      return;
    }
    final List<ItemStack> items = motion.stinger().items();
    final float scale = shown * StingerLayout.ITEM_SIZE / ITEM_MODEL_SIZE;
    final MatrixStack matrices = context.getMatrices();
    for (int index = 0; index < items.size() && layout.fitsItem(index); index++) {
      matrices.push();
      matrices.translate(layout.itemMiddle(index), StingerLayout.PICTURE_MIDDLE, 0.0F);
      matrices.scale(scale, scale, 1.0F);
      matrices.translate(-ITEM_MODEL_SIZE / 2.0F, -ITEM_MODEL_SIZE / 2.0F, 0.0F);
      context.drawItem(items.get(index), 0, 0);
      matrices.pop();
    }
  }
}
