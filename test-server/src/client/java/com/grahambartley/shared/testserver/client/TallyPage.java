package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.journal.client.api.LivePage;
import com.grahambartley.shared.journal.client.api.PageView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import vazkii.patchouli.api.IComponentRenderContext;

final class TallyPage implements LivePage {

  private int count;
  private int rowTop;
  private int rowBottom;

  @Override
  public void draw(final PageView page) {
    int top = page.title(Text.translatable("gb_test_server.journal.tally.title"));
    top =
        page.write(
            Text.translatable(
                "gb_test_server.journal.tally.health",
                (int) MinecraftClient.getInstance().player.getHealth()),
            top);
    rowTop = top + PageView.GAP;
    rowBottom =
        page.write(
            Text.translatable("gb_test_server.journal.tally.count", count),
            rowTop,
            page.book().getHeaderColor());
  }

  @Override
  public boolean click(
      final IComponentRenderContext book, final double x, final double y, final int button) {
    if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || y < rowTop || y >= rowBottom) {
      return false;
    }
    count++;
    return true;
  }
}
