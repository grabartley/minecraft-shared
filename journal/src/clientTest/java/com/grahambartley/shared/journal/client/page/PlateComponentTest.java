package com.grahambartley.shared.journal.client.page;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.gson.Gson;
import com.grahambartley.shared.journal.client.api.PlateStyle;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.mockito.verification.VerificationMode;
import vazkii.patchouli.api.IComponentRenderContext;

class PlateComponentTest {

  private static final Identifier ART = Identifier.of("plate_test", "textures/camp.png");
  private static final Identifier BOOK_TEXTURE = Identifier.of("plate_test", "textures/book.png");

  private final DrawContext graphics = mock(DrawContext.class);
  private final IComponentRenderContext book = mock(IComponentRenderContext.class);

  @BeforeEach
  void book() {
    when(graphics.getMatrices()).thenReturn(new MatrixStack());
    when(book.getBookTexture()).thenReturn(BOOK_TEXTURE);
  }

  private static PlateComponent plate(final String image) {
    final PlateComponent plate =
        new Gson().fromJson("{\"image\": \"" + image + "\"}", PlateComponent.class);
    plate.onVariablesAvailable(value -> value, null);
    return plate;
  }

  private void draw(final PlateStyle style) {
    try (MockedStatic<RenderSystem> blending = mockStatic(RenderSystem.class)) {
      plate(ART.toString()).draw(graphics, book, style);
    }
  }

  private void verifyFrame(final VerificationMode times) {
    verify(graphics, times)
        .drawTexture(
            eq(BOOK_TEXTURE),
            eq(5),
            eq(7),
            eq(405.0F),
            eq(149.0F),
            eq(106),
            eq(106),
            eq(512),
            eq(256));
  }

  @Test
  @DisplayName("a plate with no image is refused")
  void noImage() {
    assertThrows(IllegalArgumentException.class, () -> plate(""));
  }

  @Test
  @DisplayName("a plate as drawn has a frame and no paper of its own")
  void asDrawn() {
    draw(PlateStyle.AS_DRAWN);
    verify(graphics, never()).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
    verifyFrame(times(1));
  }

  @Test
  @DisplayName("a styled plate lays its paper down first and can leave the frame out")
  void styled() {
    draw(PlateStyle.ink(0xFFFFFF).onPaper(0x234A86).unframed());
    final InOrder order = inOrder(graphics);
    order.verify(graphics).fill(8, 10, 108, 110, 0xFF234A86);
    order.verify(graphics).drawTexture(eq(ART), eq(0), eq(0), eq(0), eq(0), eq(200), eq(200));
    verify(graphics, never())
        .drawTexture(
            any(),
            anyInt(),
            anyInt(),
            any(Float.class),
            any(Float.class),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt());
  }

  @Test
  @DisplayName("the ink colours the art and nothing drawn after it")
  void ink() {
    draw(PlateStyle.ink(0xFF0033));
    final InOrder order = inOrder(graphics);
    order.verify(graphics).setShaderColor(1.0F, 0.0F, 0.2F, 1.0F);
    order.verify(graphics).drawTexture(eq(ART), eq(0), eq(0), eq(0), eq(0), eq(200), eq(200));
    order.verify(graphics).setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    verifyFrame(times(1));
  }
}
