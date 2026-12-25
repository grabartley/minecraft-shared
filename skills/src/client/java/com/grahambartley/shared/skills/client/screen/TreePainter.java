package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.SkillNames;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.SkillBranchLook;
import com.grahambartley.shared.skills.client.api.SkillLineStyle;
import com.grahambartley.shared.skills.client.api.SkillStroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.MutableText;
import net.minecraft.util.Identifier;

record TreePainter(Pen pen, TabView view, List<SkillSpot> spots, int scroll) {

  static final int PIP = 4;
  static final int PIP_GAP = 1;
  private static final int EMBLEM = PowerBarLook.ICON_SIZE;
  private static final int EMBLEM_GAP = 4;
  private static final int BANNER_PAD = 8;
  private static final int MOST_NAME = 180;
  private static final int BANNER_TEXT_TOP = (SkillLayout.BANNER - Pen.LETTER_HEIGHT) / 2;
  private static final int EMBLEM_LIFT = (EMBLEM - SkillLayout.BANNER) / 2;
  private static final float DIM = 0.45F;

  static int bannerWidth(final TextRenderer text, final TabView view) {
    return view.bands().stream()
        .mapToInt(band -> emblemWidth(band) + nameWidth(text, band) + BANNER_PAD * 2)
        .max()
        .orElse(0);
  }

  void draw() {
    for (int band = 0; band < view.bands().size(); band++) {
      banner(view.bands().get(band), pen.layout().bannerY(band, scroll));
    }
    lines();
    spots.stream()
        .filter(spot -> spot.y() + spot.size() + PIP > pen.layout().viewTop())
        .filter(spot -> spot.y() < pen.layout().viewBottom())
        .forEach(this::skill);
  }

  private void banner(final Band band, final int y) {
    final int x = pen.layout().contentLeft();
    band.branch().emblem().ifPresent(emblem -> pen.icon(emblem, x, y - EMBLEM_LIFT));
    final SkillBranchLook look = view.looks().get(band.id());
    final MutableText name =
        SkillNames.branch(band.id())
            .styled(
                style ->
                    style
                        .withStrikethrough(look == SkillBranchLook.CLOSED)
                        .withUnderline(look == SkillBranchLook.CHOSEN));
    final int left = x + emblemWidth(band);
    final int width = nameWidth(pen.text(), band) + BANNER_PAD * 2;
    pen.sprite(pen.theme().header(), left, y, width, SkillLayout.BANNER);
    pen.centred(
        pen.cut(name, MOST_NAME),
        left + width / 2,
        y + BANNER_TEXT_TOP,
        switch (look) {
          case PLAIN -> pen.theme().textColour();
          case CHOSEN -> pen.theme().titleColour();
          case CLOSED -> pen.theme().mutedColour();
        });
  }

  private void lines() {
    final SkillLineStyle style = pen.theme().lines();
    final Map<Identifier, SkillSpot> byId =
        spots.stream().collect(Collectors.toMap(spot -> spot.skill().id(), Function.identity()));
    final List<LineRoute> unlit = new ArrayList<>();
    final List<LineRoute> lit = new ArrayList<>();
    for (final SkillSpot spot : spots) {
      for (final Identifier need : spot.skill().skill().requires()) {
        final SkillSpot from = byId.get(need);
        if (from != null && from.band() == spot.band()) {
          (from.skill().rank() > 0 ? lit : unlit)
              .add(LineRoute.between(from, spot, pen.layout(), style.reach()));
        }
      }
    }
    style
        .edge()
        .ifPresent(
            edge -> {
              unlit.forEach(route -> stroke(route, edge));
              lit.forEach(route -> stroke(route, edge));
            });
    unlit.forEach(route -> stroke(route, style.unlit()));
    lit.forEach(route -> stroke(route, style.lit()));
  }

  private void stroke(final LineRoute route, final SkillStroke stroke) {
    for (final LineRoute.Piece piece : route.pieces(stroke)) {
      stroke
          .sprites()
          .ifPresentOrElse(
              sprites ->
                  pen.sprite(
                      piece.down() ? sprites.down() : sprites.across(),
                      piece.x(),
                      piece.y(),
                      piece.width(),
                      piece.height()),
              () ->
                  pen.context()
                      .fill(
                          piece.x(),
                          piece.y(),
                          piece.x() + piece.width(),
                          piece.y() + piece.height(),
                          stroke.colour()));
    }
  }

  private void skill(final SkillSpot spot) {
    final SkillView skill = spot.skill();
    pen.sprite(
        switch (skill.state()) {
          case LEARNED -> pen.theme().learnedFrame();
          case AVAILABLE -> pen.theme().availableFrame();
          case LOCKED -> pen.theme().lockedFrame();
        },
        spot.x(),
        spot.y(),
        spot.size(),
        spot.size());
    final int inset = (spot.size() - PowerBarLook.ICON_SIZE) / 2;
    pen.icon(
        skill.skill().icon(),
        spot.x() + inset,
        spot.y() + inset,
        skill.state() == SkillView.State.LOCKED ? DIM : 1.0F);
    pips(spot, skill.rank(), skill.skill().maxRank());
  }

  private void pips(final SkillSpot spot, final int rank, final int most) {
    if (most < 2) {
      return;
    }
    final int left = spot.x() + (spot.size() - most * (PIP + PIP_GAP) + PIP_GAP) / 2;
    for (int pip = 0; pip < most; pip++) {
      pen.sprite(
          pip < rank ? pen.theme().rankPip() : pen.theme().emptyPip(),
          left + pip * (PIP + PIP_GAP),
          spot.y() + spot.size() - PIP / 2,
          PIP,
          PIP);
    }
  }

  private static int emblemWidth(final Band band) {
    return band.branch().emblem().isPresent() ? EMBLEM + EMBLEM_GAP : 0;
  }

  private static int nameWidth(final TextRenderer text, final Band band) {
    return Math.min(MOST_NAME, text.getWidth(SkillNames.branch(band.id())));
  }
}
