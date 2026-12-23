package com.grahambartley.shared.journal.client.page;

import com.grahambartley.shared.journal.JournalModule;
import com.grahambartley.shared.journal.client.api.PageView;
import com.grahambartley.shared.journal.client.api.PlateStyle;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import vazkii.patchouli.api.IComponentRenderContext;
import vazkii.patchouli.api.ICustomComponent;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.PatchouliAPI;

public final class PlateComponent implements ICustomComponent {

  private static final int FRAME = 106;
  private static final int FRAME_U = 405;
  private static final int FRAME_V = 149;
  private static final int BOOK_TEXTURE_WIDTH = 512;
  private static final int BOOK_TEXTURE_HEIGHT = 256;
  private static final int LEFT = PageView.WIDTH / 2 - FRAME / 2;
  private static final int TOP = 7;
  private static final int EDGE = 3;
  private static final int DRAWN = 100;
  private static final int ART = 200;
  private static final float SCALE = (float) DRAWN / ART;

  private String image;
  private transient Identifier texture;

  public static void register() {
    PageTemplate.register(JournalModule.id("plate"), PlateComponent.class, "image", "#image");
  }

  @Override
  public void onVariablesAvailable(
      final UnaryOperator<IVariable> lookup, final RegistryWrapper.WrapperLookup registries) {
    final String named = lookup.apply(IVariable.wrap(image, registries)).asString();
    if (named.isEmpty()) {
      throw new IllegalArgumentException("A plate page needs an \"image\"");
    }
    texture = Identifier.of(named);
  }

  @Override
  public void build(final int componentX, final int componentY, final int pageNum) {}

  @Override
  public void render(
      final DrawContext graphics,
      final IComponentRenderContext context,
      final float tickDelta,
      final int mouseX,
      final int mouseY) {
    draw(graphics, context, PlateStyles.of(PatchouliAPI.get().getOpenBookGui()));
  }

  void draw(
      final DrawContext graphics, final IComponentRenderContext context, final PlateStyle style) {
    final int left = LEFT + EDGE;
    final int top = TOP + EDGE;
    style
        .paper()
        .ifPresent(
            color ->
                graphics.fill(
                    left, top, left + DRAWN, top + DRAWN, ColorHelper.Argb.fullAlpha(color)));
    RenderSystem.enableBlend();
    drawArt(graphics, left, top, style.ink());
    if (style.framed()) {
      graphics.drawTexture(
          context.getBookTexture(),
          LEFT,
          TOP,
          FRAME_U,
          FRAME_V,
          FRAME,
          FRAME,
          BOOK_TEXTURE_WIDTH,
          BOOK_TEXTURE_HEIGHT);
    }
  }

  private void drawArt(final DrawContext graphics, final int left, final int top, final int ink) {
    graphics.setShaderColor(
        ColorHelper.Argb.getRed(ink) / 255.0F,
        ColorHelper.Argb.getGreen(ink) / 255.0F,
        ColorHelper.Argb.getBlue(ink) / 255.0F,
        1.0F);
    graphics.getMatrices().push();
    graphics.getMatrices().translate(left, top, 0);
    graphics.getMatrices().scale(SCALE, SCALE, SCALE);
    graphics.drawTexture(texture, 0, 0, 0, 0, ART, ART);
    graphics.getMatrices().pop();
    graphics.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
  }
}
