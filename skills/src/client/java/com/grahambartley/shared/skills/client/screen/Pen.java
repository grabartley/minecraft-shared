package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import com.grahambartley.shared.skills.client.bar.SkillIcon;
import com.grahambartley.shared.skills.client.bar.SmallText;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

record Pen(DrawContext context, TextRenderer text, SkillTheme theme, SkillLayout layout) {

  static final int LETTER_HEIGHT = 7;
  private static final String CUT = "...";
  private static final int OUTLINE_GAP = 1;

  void sprite(
      final Identifier sprite, final int x, final int y, final int width, final int height) {
    context.drawGuiTexture(sprite, x, y, width, height);
  }

  void icon(final Identifier icon, final int x, final int y) {
    SkillIcon.draw(context, icon, x, y);
  }

  void icon(final Identifier icon, final int x, final int y, final float light) {
    context.setShaderColor(light, light, light, 1.0F);
    icon(icon, x, y);
    context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
  }

  void centredIcon(final Identifier icon, final int x, final int y) {
    icon(icon, x - PowerBarLook.ICON_SIZE / 2, y - PowerBarLook.ICON_SIZE / 2);
  }

  void left(final Text shown, final int x, final int y, final int colour) {
    context.drawTextWithShadow(text, shown, x, y, colour);
  }

  void centred(final Text shown, final int x, final int y, final int colour) {
    context.drawCenteredTextWithShadow(text, shown, x, y, colour);
  }

  void centred(final OrderedText shown, final int x, final int y, final int colour) {
    context.drawCenteredTextWithShadow(text, shown, x, y, colour);
  }

  void small(final String shown, final int x, final int y, final int colour) {
    SmallText.draw(context, text, shown, x, y, colour);
  }

  void outline(final ScreenSpots.Box box) {
    context.drawBorder(
        box.x() - OUTLINE_GAP,
        box.y() - OUTLINE_GAP,
        box.width() + OUTLINE_GAP * 2,
        box.height() + OUTLINE_GAP * 2,
        theme.focusColour());
  }

  OrderedText cut(final Text shown, final int room) {
    if (text.getWidth(shown) <= room) {
      return shown.asOrderedText();
    }
    final int kept = room - text.getWidth(CUT);
    return kept <= 0
        ? OrderedText.EMPTY
        : Language.getInstance()
            .reorder(
                StringVisitable.concat(text.trimToWidth(shown, kept), StringVisitable.plain(CUT)));
  }
}
