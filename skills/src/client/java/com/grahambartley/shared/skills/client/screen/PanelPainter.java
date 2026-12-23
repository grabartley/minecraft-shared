package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.client.api.SkillTab;
import com.grahambartley.shared.skills.client.bar.KeyLabel;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

record PanelPainter(Pen pen, TabView view) {

  static final int FOOTER_GAP = 6;
  static final int FOOTER_LINE = 11;
  private static final int FRAME = SkillLayout.BORDER;
  private static final int SHADE = 8;

  static int footerHeight(final SkillTab tab) {
    return tab.footerLines() > 0 ? FOOTER_GAP + tab.footerLines() * FOOTER_LINE : 0;
  }

  static PointsRow points(final TextRenderer text, final int centre, final int top) {
    final String most = Integer.toString(PointsRow.SIZED_FOR);
    return PointsRow.centred(
        centre, top, text.getWidth(most), text.getWidth(ScreenTexts.points(most, most)));
  }

  PointsRow points() {
    final int free = pen.text().getWidth(Integer.toString(view.progress().free()));
    return PointsRow.centred(
        pen.layout().centre(), pen.layout().pointsY(), free, pen.text().getWidth(pointsText()));
  }

  void panel() {
    final SkillLayout layout = pen.layout();
    pen.sprite(pen.theme().panel(), layout.left(), layout.top(), layout.width(), layout.height());
    pen.centred(
        pen.cut(view.tab().title(), layout.width() - SkillLayout.PAD * 2),
        layout.centre(),
        layout.top() + SkillLayout.PAD,
        pen.theme().titleColour());
    drawPoints();
    footer();
  }

  void tabs(final List<SkillTab> tabs, final TabRow row, final Optional<Target> pointed) {
    for (int index = 0; index < tabs.size(); index++) {
      final SkillTab tab = tabs.get(index);
      final boolean selected = tab == view.tab();
      final boolean hovered = pointed.filter(new Target.OfTab(tab)::equals).isPresent();
      final int left = row.lefts().get(index);
      pen.sprite(
          selected
              ? pen.theme().selectedTab()
              : hovered ? pen.theme().hoveredTab() : pen.theme().tab(),
          left,
          row.y(),
          row.widths().get(index),
          TabRow.HEIGHT);
      pen.icon(tab.icon(), left + TabRow.PAD, row.y() + (TabRow.HEIGHT - PowerBarRow.ICON) / 2);
      final Text name = tab.name();
      pen.context()
          .drawTextWithShadow(
              pen.text(),
              pen.cut(
                  name.copy().styled(style -> style.withUnderline(selected)), row.nameRoom(index)),
              row.nameX(index),
              row.y() + (TabRow.HEIGHT - Pen.LETTER_HEIGHT) / 2,
              selected ? pen.theme().titleColour() : pen.theme().textColour());
    }
  }

  void edges(final int scroll) {
    final SkillLayout layout = pen.layout();
    final int left = layout.left() + FRAME;
    final int right = layout.right() - FRAME;
    final int dark = pen.theme().shadeColour();
    final int clear = dark & 0xFFFFFF;
    if (scroll > 0) {
      pen.context()
          .fillGradient(left, layout.viewTop(), right, layout.viewTop() + SHADE, dark, clear);
    }
    if (scroll < layout.maxScroll()) {
      pen.context()
          .fillGradient(left, layout.viewBottom() - SHADE, right, layout.viewBottom(), clear, dark);
    }
    rule(left, right, layout.viewTop() - 2);
    rule(left, right, layout.viewBottom());
  }

  void scroller(final int scroll, final boolean lit) {
    final SkillLayout layout = pen.layout();
    if (!layout.scrolls()) {
      return;
    }
    pen.sprite(
        pen.theme().scrollerTrack(),
        layout.scrollerX(),
        layout.viewTop(),
        SkillLayout.SCROLLER,
        layout.viewHeight());
    pen.sprite(
        lit ? pen.theme().hoveredScroller() : pen.theme().scroller(),
        layout.scrollerX(),
        layout.thumbY(scroll),
        SkillLayout.SCROLLER,
        layout.thumbHeight());
  }

  void powerBar(final Optional<CarriedPower> carried, final OptionalInt target) {
    if (view.bar().isEmpty()) {
      return;
    }
    final PowerBarRow row = PowerBarRow.in(pen.layout());
    for (final int slot : PowerBar.IN_ORDER) {
      final Optional<Identifier> icon = view.onSlot(slot).map(Skill::icon);
      final boolean lifted = carried.filter(power -> power.isFrom(slot)).isPresent();
      final boolean aimed = carried.isPresent() && target.isPresent() && target.getAsInt() == slot;
      final int x = row.slotX(slot);
      pen.sprite(
          slotSprite(icon.isPresent(), lifted, aimed),
          x,
          row.top(),
          PowerBarRow.SLOT,
          PowerBarRow.SLOT);
      if (!lifted) {
        icon.ifPresent(
            shown -> pen.icon(shown, x + PowerBarRow.INSET, row.top() + PowerBarRow.INSET));
      }
      pen.small(
          KeyLabel.of(SkillKeys.power(slot)),
          x + PowerBarRow.INSET - 1,
          row.top() + PowerBarRow.INSET - 1,
          PowerBarLook.of(view.tab().pool()).keyColour());
    }
  }

  private Identifier slotSprite(final boolean filled, final boolean lifted, final boolean aimed) {
    if (aimed) {
      return pen.theme().targetSlot();
    }
    if (lifted) {
      return pen.theme().liftedSlot();
    }
    return filled ? pen.theme().slot() : pen.theme().emptySlot();
  }

  private void rule(final int left, final int right, final int y) {
    pen.context().fill(left, y, right, y + 1, pen.theme().ruleEdgeColour());
    pen.context().fill(left, y + 1, right, y + 2, pen.theme().ruleColour());
  }

  private Text pointsText() {
    return ScreenTexts.points(
        Integer.toString(view.progress().earned() + view.progress().given()),
        Integer.toString(view.progress().spent()));
  }

  private void drawPoints() {
    final PointsRow row = points();
    final int free = view.progress().free();
    pen.icon(pen.theme().point(), row.left(), row.top() + (PointsRow.HEIGHT - PointsRow.ICON) / 2);
    pen.context().getMatrices().push();
    pen.context().getMatrices().translate(row.countX(), row.countTop(), 0.0F);
    pen.context().getMatrices().scale(PointsRow.COUNT_SCALE, PointsRow.COUNT_SCALE, 1.0F);
    pen.left(
        Text.literal(Integer.toString(free)),
        0,
        0,
        free > 0 ? pen.theme().titleColour() : pen.theme().mutedColour());
    pen.context().getMatrices().pop();
    pen.left(pointsText(), row.detailX(), row.top(), pen.theme().mutedColour());
    pen.sprite(
        pen.theme().experienceBar(),
        row.detailX(),
        row.barTop(),
        row.detailWidth(),
        PointsRow.BAR_HEIGHT);
    final int filled = row.filled(view.progress().experience(), view.pointCost());
    if (filled > 0) {
      pen.sprite(
          pen.theme().experienceFill(),
          row.detailX() + PointsRow.BAR_BORDER,
          row.barTop() + PointsRow.BAR_BORDER,
          filled,
          PointsRow.BAR_HEIGHT - PointsRow.BAR_BORDER * 2);
    }
    pen.centred(
        ScreenTexts.experience(view), row.barCentre(), row.barTextTop(), pen.theme().textColour());
  }

  private void footer() {
    final List<Text> lines = view.footer();
    for (int line = 0; line < lines.size(); line++) {
      pen.centred(
          lines.get(line),
          pen.layout().centre(),
          pen.layout().bottom() + FOOTER_GAP + line * FOOTER_LINE,
          line == 0 ? pen.theme().titleColour() : pen.theme().mutedColour());
    }
  }
}
