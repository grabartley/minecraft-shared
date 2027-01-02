package com.grahambartley.shared.hud.client.stinger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.hud.client.api.FilmStrip;
import com.grahambartley.shared.hud.client.api.Ribbon;
import com.grahambartley.shared.hud.client.api.Stinger;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrapExtension.class)
class StingerDrawingTest {

  private static final Identifier STAR = Identifier.of("test", "star");
  private static final Identifier SPARKS = Identifier.of("test", "sparks");
  private static final Identifier RIBBON = Identifier.of("test", "ribbon");
  private static final Text WORDS = Text.literal("You win");
  private static final Stinger STINGER =
      Stinger.lasting(4.0)
          .withLayer(FilmStrip.once(STAR, 48, 16), 0.4)
          .withRibbon(new Ribbon(RIBBON, WORDS, 0xFFF3E0AE, 1.1))
          .withLayer(FilmStrip.looping(SPARKS, 64, 20), 3.0);

  private final DrawContext context = mock(DrawContext.class);
  private final MatrixStack matrices = new MatrixStack();
  private final TextRenderer font = mock(TextRenderer.class);
  private MockedStatic<RenderSystem> renderSystem;

  @BeforeEach
  void openAScreen() {
    renderSystem = mockStatic(RenderSystem.class);
    when(context.getMatrices()).thenReturn(matrices);
    when(context.getScaledWindowWidth()).thenReturn(320);
    when(context.getScaledWindowHeight()).thenReturn(240);
    when(font.getWidth(WORDS)).thenReturn(80);
  }

  @AfterEach
  void closeIt() {
    renderSystem.close();
  }

  private void draw(final Stinger stinger, final double seconds) {
    new StingerDrawing(context, font, new StingerMotion(stinger, seconds)).draw(0);
  }

  @Test
  void drawsTheRibbonOverTheLayersBeforeItAndUnderTheOnesAfter() {
    draw(STINGER, 3.5);
    final InOrder order = inOrder(context);
    order.verify(context).drawTexture(STAR, 136, 9, 0.0F, 720.0F, 48, 48, 48, 768);
    order.verify(context).drawGuiTexture(RIBBON, 102, 56, 116, 22);
    order.verify(context).drawText(font, WORDS, 120, 63, 0xFFF3E0AE, true);
    order.verify(context).drawTexture(SPARKS, 128, 1, 0.0F, 320.0F, 64, 64, 64, 1280);
  }

  @Test
  void aPartIsNotDrawnBeforeItsTime() {
    draw(STINGER, 1.0);
    verify(context).drawTexture(STAR, 136, 9, 0.0F, 288.0F, 48, 48, 48, 768);
    verify(context, never())
        .drawGuiTexture(any(Identifier.class), anyInt(), anyInt(), anyInt(), anyInt());
    verify(context, never())
        .drawText(
            any(TextRenderer.class), any(Text.class), anyInt(), anyInt(), anyInt(), anyBoolean());
    verify(context, never())
        .drawTexture(
            eq(SPARKS),
            anyInt(),
            anyInt(),
            anyFloat(),
            anyFloat(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt());
  }

  @Test
  void theRibbonIsNarrowAndEmptyWhileItOpens() {
    draw(STINGER, 1.15);
    verify(context).drawGuiTexture(eq(RIBBON), anyInt(), eq(56), eq(70), eq(22));
    verify(context, never())
        .drawText(
            any(TextRenderer.class), any(Text.class), anyInt(), anyInt(), anyInt(), anyBoolean());
  }

  @Test
  void thePictureAndTheTextFadeTogetherAndTheColourIsPutBack() {
    draw(STINGER, 3.8);
    verify(context).drawText(font, WORDS, 120, 63, 0x80F3E0AE, true);
    final InOrder order = inOrder(context);
    order.verify(context).setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
    order.verify(context).drawGuiTexture(RIBBON, 102, 56, 116, 22);
    order.verify(context).setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
    final ArgumentCaptor<Float> alpha = ArgumentCaptor.forClass(Float.class);
    verify(context, atLeastOnce()).setShaderColor(eq(1.0F), eq(1.0F), eq(1.0F), alpha.capture());
    assertEquals(1.0F, alpha.getAllValues().getLast());
  }

  @ParameterizedTest
  @CsvSource({"80, 0, 1.0, 0.0", "604, 0, 0.5, 0.0", "604, 1, 0.5, 17.0", "80, 9, 0.5128205, 40.0"})
  void hangsBelowTheBossBarsAndShrinksForALongText(
      final int textWidth, final int bossBars, final float scale, final float top) {
    when(font.getWidth(WORDS)).thenReturn(textWidth);
    final List<Matrix4f> drawnWith = new ArrayList<>();
    doAnswer(call -> drawnWith.add(new Matrix4f(matrices.peek().getPositionMatrix())))
        .when(context)
        .drawGuiTexture(eq(RIBBON), anyInt(), anyInt(), anyInt(), anyInt());
    new StingerDrawing(context, font, new StingerMotion(STINGER, 2.0)).draw(bossBars);
    assertEquals(1, drawnWith.size());
    assertEquals(scale, drawnWith.getFirst().m00(), 1.0e-6F);
    assertEquals(scale, drawnWith.getFirst().m11(), 1.0e-6F);
    assertEquals(top, drawnWith.getFirst().m31(), 1.0e-6F);
  }

  @ParameterizedTest
  @CsvSource({"1.9, 2, 0", "3.0, 2, 2", "3.0, 9, 3"})
  void itemsComeInOnTimeAndOnlyAsManyAsFit(final double seconds, final int items, final int drawn) {
    draw(STINGER.withItems(Collections.nCopies(items, new ItemStack(Items.DIAMOND)), 2.0), seconds);
    verify(context, times(drawn)).drawItem(any(ItemStack.class), eq(0), eq(0));
  }
}
