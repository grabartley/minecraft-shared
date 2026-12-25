package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.client.api.SkillRequests;
import com.grahambartley.shared.skills.client.api.SkillTab;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import com.grahambartley.shared.skills.client.bar.SkillIcon;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

final class SkillScreen extends Screen {

  private static final float CARRIED_Z = 300.0F;
  private static final int LIFT = 6;

  private final SkillScroll scroll = new SkillScroll();
  private final Selection selection = new Selection();
  private List<SkillTab> tabs = List.of();
  private SkillTab tab;
  private TabView view;
  private SkillLayout layout;
  private TabRow tabRow;
  private Optional<PressedPower> pressed = Optional.empty();
  private Optional<CarriedPower> carried = Optional.empty();
  private OptionalDouble grabbed = OptionalDouble.empty();
  private double mouseX;
  private double mouseY;

  SkillScreen(final SkillTab tab) {
    super(tab.title());
    this.tab = tab;
  }

  @Override
  public Text getTitle() {
    return tab.title();
  }

  @Override
  public Text getNarratedTitle() {
    return net.minecraft.screen.ScreenTexts.joinSentences(
        getTitle(),
        ScreenTexts.freePoints(view.progress()),
        ScreenTexts.EXPERIENCE_HINT,
        ScreenTexts.experience(view));
  }

  @Override
  public boolean shouldPause() {
    return false;
  }

  @Override
  public void onDisplayed() {
    final MinecraftClient game = MinecraftClient.getInstance();
    final long window = game.getWindow().getHandle();
    selection.open(
        !game.getNavigationType().isKeyboard(),
        KeyAction.KEYS.stream().filter(key -> InputUtil.isKeyPressed(window, key)).toList());
  }

  @Override
  protected void init() {
    OpenTabs.use(tab);
    tabs = OpenTabs.of(client.player).tabs();
    view = TabView.of(client.player, tab);
    layout = ScreenPlan.layout(textRenderer, width, height, view, tabs.size() > 1);
    tabRow = ScreenPlan.tabRow(textRenderer, layout, tabs);
    pressed = Optional.empty();
    carried = Optional.empty();
    grabbed = OptionalDouble.empty();
    scroll.fit(layout.maxScroll());
    final ScreenSpots still = spots(0);
    for (final Target target : still.inOrder()) {
      still
          .box(target)
          .map(box -> ScreenPlan.place(target, box, layout))
          .ifPresent(place -> addPart(target, place));
    }
  }

  private void addPart(final Target target, final ScreenRect place) {
    addSelectableChild(new ScreenPart(target, place, this::isPointedAt, this::narrate));
  }

  @Override
  protected void clearAndInit() {
    selection.keep(focused());
    super.clearAndInit();
  }

  @Override
  protected void setInitialFocus() {
    selection.start(spots(0).inOrder(), tab).flatMap(this::part).ifPresent(this::setInitialFocus);
  }

  @Override
  public void setFocused(@Nullable final Element element) {
    super.setFocused(element);
    if (element instanceof final ScreenPart part
        && part.target() instanceof final Target.OfSkill skill) {
      reveal(skill);
    }
  }

  private void reveal(final Target.OfSkill skill) {
    spots(0)
        .box(skill)
        .ifPresent(
            box ->
                scroll.reveal(
                    box.y() - layout.viewTop() - SkillLayout.REVEAL,
                    box.y() + box.height() - layout.viewTop() + SkillLayout.REVEAL,
                    layout.viewHeight(),
                    layout.maxScroll()));
  }

  @Override
  public void tick() {
    final OpenTabs open = OpenTabs.of(client.player);
    if (open.tabs().isEmpty()) {
      close();
      open.tell(client.player);
      return;
    }
    if (!open.tabs().contains(tab)) {
      show(open.current().orElseThrow());
      return;
    }
    final TabView now = TabView.of(client.player, tab);
    if (open.tabs().equals(tabs) && now.hasShapeOf(view)) {
      view = now;
    } else {
      clearAndInit();
    }
  }

  @Override
  public void renderBackground(
      final DrawContext context, final int mouseAtX, final int mouseAtY, final float delta) {
    tab.theme()
        .backdrop()
        .ifPresentOrElse(
            backdrop -> backdrop.paint(context, width, height),
            () -> super.renderBackground(context, mouseAtX, mouseAtY, delta));
  }

  @Override
  public void render(
      final DrawContext context, final int mouseAtX, final int mouseAtY, final float delta) {
    super.render(context, mouseAtX, mouseAtY, delta);
    mouseX = layout.unzoom(mouseAtX);
    mouseY = layout.unzoom(mouseAtY);
    scroll.step(client.getRenderTickCounter().getLastFrameDuration());
    final Pen pen = new Pen(context, textRenderer, tab.theme(), layout);
    final PanelPainter panel = new PanelPainter(pen, view);
    final ScreenSpots spots = spots(scroll.shown());
    context.getMatrices().push();
    context.getMatrices().scale((float) layout.zoom(), (float) layout.zoom(), 1.0F);
    panel.panel();
    if (tabs.size() > 1) {
      panel.tabs(tabs, tabRow, pointed());
    }
    drawTree(context, pen, panel, spots);
    panel.powerBar(carried, aimedSlot());
    focused()
        .filter(target -> !(target instanceof Target.OfSkill))
        .flatMap(spots::box)
        .ifPresent(pen::outline);
    carried.ifPresent(power -> drawCarried(context, spots, power));
    context.getMatrices().pop();
    if (carried.isEmpty()) {
      drawCard(context, panel, spots, mouseAtX, mouseAtY);
    }
  }

  private void drawTree(
      final DrawContext context, final Pen pen, final PanelPainter panel, final ScreenSpots spots) {
    context.enableScissor(
        layout.screen(layout.left() + SkillLayout.BORDER),
        layout.screen(layout.viewTop()),
        layout.screen(layout.right() - SkillLayout.BORDER),
        layout.screen(layout.viewBottom()));
    new TreePainter(pen, view, spots.skills(), scroll.shown()).draw();
    focused().filter(Target.OfSkill.class::isInstance).flatMap(spots::box).ifPresent(pen::outline);
    context.disableScissor();
    panel.edges(scroll.shown());
    panel.scroller(
        scroll.shown(), grabbed.isPresent() || layout.overThumb(mouseX, mouseY, scroll.shown()));
  }

  private void drawCarried(
      final DrawContext context, final ScreenSpots spots, final CarriedPower power) {
    final Identifier icon = view.data().skills().get(power.skill()).icon();
    context.getMatrices().push();
    context.getMatrices().translate(0.0F, 0.0F, CARRIED_Z);
    if (selection.byMouse()) {
      SkillIcon.draw(
          context, icon, (int) mouseX - PowerBarRow.ICON / 2, (int) mouseY - PowerBarRow.ICON / 2);
    } else {
      focused()
          .flatMap(spots::box)
          .ifPresent(
              box ->
                  SkillIcon.draw(
                      context,
                      icon,
                      box.x() + (box.width() - PowerBarRow.ICON) / 2,
                      box.y() - LIFT));
    }
    context.getMatrices().pop();
  }

  private void drawCard(
      final DrawContext context,
      final PanelPainter panel,
      final ScreenSpots spots,
      final int mouseAtX,
      final int mouseAtY) {
    final SkillTheme theme = tab.theme();
    if (!selection.byMouse()) {
      focused()
          .filter(spots::isShown)
          .ifPresent(
              target ->
                  spots
                      .box(target)
                      .ifPresent(
                          box ->
                              CardPainter.draw(
                                  context,
                                  textRenderer,
                                  theme,
                                  card(target),
                                  new CardPainter.Anchor(
                                      layout.screen(box.x()),
                                      layout.screen(box.x() + box.width()),
                                      layout.screen(box.y())))));
      return;
    }
    CardPainter.draw(
        context,
        textRenderer,
        theme,
        pointed().map(this::card).orElseGet(() -> pointsCard(panel.points())),
        CardPainter.Anchor.mouse(mouseAtX, mouseAtY));
  }

  private List<Text> pointsCard(final PointsRow row) {
    if (row.overCount(mouseX, mouseY)) {
      return List.of(ScreenTexts.freePoints(view.progress()));
    }
    return row.overBar(mouseX, mouseY) ? List.of(ScreenTexts.EXPERIENCE_HINT) : List.of();
  }

  private List<Text> card(final Target target) {
    return switch (target) {
      case Target.OfTab(final SkillTab shown) -> List.of(shown.name());
      case Target.OfSkill(final Identifier id) -> skillCard(id).lines(tab.theme());
      case Target.OfSlot(final int slot) ->
          ScreenTexts.slotCard(view.powerOn(slot), tab.theme(), selection.byMouse());
    };
  }

  private SkillCard skillCard(final Identifier id) {
    final SkillView skill = view.skills().get(id);
    return SkillCard.of(
        skill,
        rank -> tab.rankText().lines(client.player, id, skill.skill(), rank),
        tab.notes().lines(client.player, id, skill.skill()),
        isPlaceable(id),
        selection.byMouse());
  }

  private void narrate(final Target target, final NarrationMessageBuilder builder) {
    switch (target) {
      case Target.OfTab(final SkillTab shown) ->
          builder.put(NarrationPart.TITLE, Text.translatable("gui.narrate.tab", shown.name()));
      case Target.OfSkill(final Identifier id) -> {
        builder.put(NarrationPart.TITLE, ScreenTexts.skillNarration(view.skills().get(id)));
        builder.put(NarrationPart.HINT, skillCard(id).details(tab.theme()).toArray(Text[]::new));
      }
      case Target.OfSlot(final int slot) -> {
        builder.put(NarrationPart.TITLE, ScreenTexts.slotNarration(slot, view.powerOn(slot)));
        builder.put(
            NarrationPart.HINT,
            carried
                .map(power -> ScreenTexts.carrying(power.skill()))
                .orElseGet(
                    () ->
                        ScreenTexts.slotHint(view.powerOn(slot).isPresent(), selection.byMouse())));
      }
    }
  }

  @Override
  public void mouseMoved(final double mouseAtX, final double mouseAtY) {
    if (!selection.byMouse()) {
      useMouse();
    }
  }

  @Override
  public boolean mouseClicked(final double mouseAtX, final double mouseAtY, final int button) {
    if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      final boolean closes = SkillKeys.screen().matchesMouse(button);
      if (closes) {
        close();
      }
      return closes;
    }
    useMouse();
    final double x = layout.unzoom(mouseAtX);
    final double y = layout.unzoom(mouseAtY);
    if (layout.overScroller(x, y)) {
      grab(x, y);
      return true;
    }
    final Optional<Target> target = spots(scroll.shown()).at(x, y);
    target.ifPresent(
        hit -> {
          switch (hit) {
            case Target.OfTab(final SkillTab chosen) -> choose(chosen);
            case Target.OfSkill(final Identifier id) -> press(id, x, y);
            case Target.OfSlot(final int slot) ->
                carried = view.powerOn(slot).map(power -> CarriedPower.ofSlot(power, slot));
          }
        });
    return target.isPresent();
  }

  private void useMouse() {
    selection.useMouse();
    carried = Optional.empty();
    blur();
  }

  private void grab(final double x, final double y) {
    if (!layout.overThumb(x, y, scroll.shown())) {
      scroll.jump(layout.scrollForThumb(y - layout.thumbHeight() / 2.0), layout.maxScroll());
    }
    grabbed = OptionalDouble.of(y - layout.thumbY(scroll.shown()));
  }

  private boolean isPlaceable(final Identifier id) {
    return view.bar().isPresent() && view.skills().get(id).isOwnedPower();
  }

  private void press(final Identifier id, final double x, final double y) {
    if (isPlaceable(id)) {
      pressed = Optional.of(new PressedPower(id, x, y));
    } else {
      learn(id);
    }
  }

  @Override
  public boolean mouseDragged(
      final double mouseAtX,
      final double mouseAtY,
      final int button,
      final double movedX,
      final double movedY) {
    final double x = layout.unzoom(mouseAtX);
    final double y = layout.unzoom(mouseAtY);
    grabbed.ifPresent(grip -> scroll.jump(layout.scrollForThumb(y - grip), layout.maxScroll()));
    pressed
        .filter(power -> power.isMovedTo(x, y))
        .ifPresent(
            power -> {
              carried = Optional.of(CarriedPower.ofSkill(power.skill()));
              pressed = Optional.empty();
            });
    return grabbed.isPresent() || carried.isPresent();
  }

  @Override
  public boolean mouseReleased(final double mouseAtX, final double mouseAtY, final int button) {
    if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      return false;
    }
    final boolean held = grabbed.isPresent() || pressed.isPresent() || carried.isPresent();
    grabbed = OptionalDouble.empty();
    pressed.ifPresent(power -> learn(power.skill()));
    pressed = Optional.empty();
    putDown(spots(scroll.shown()).slotAt(layout.unzoom(mouseAtX), layout.unzoom(mouseAtY)));
    return held;
  }

  @Override
  public boolean mouseScrolled(
      final double mouseAtX, final double mouseAtY, final double across, final double down) {
    scroll.by(-down * layout.laneStep(), layout.maxScroll());
    return layout.scrolls();
  }

  @Override
  public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
    if (key == GLFW.GLFW_KEY_ESCAPE && carried.isPresent()) {
      carried = Optional.empty();
      return true;
    }
    if (SkillKeys.screen().matchesKey(key, scanCode)) {
      if (OpenTabs.keyTakesEffect()) {
        close();
      }
      return true;
    }
    if (key == GLFW.GLFW_KEY_TAB && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
      turn((modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1);
      return true;
    }
    final OptionalDouble moved =
        getFocused() == null ? ScrollKeys.anywhere(key, layout) : ScrollKeys.jump(key, layout);
    if (moved.isPresent()) {
      scroll.by(moved.getAsDouble(), layout.maxScroll());
      return true;
    }
    if (key == GLFW.GLFW_KEY_TAB || ScrollKeys.isArrow(key)) {
      selection.useKeys();
    }
    final Optional<KeyAction> action = focused().flatMap(target -> actionOf(target, key));
    if (action.isEmpty()) {
      return super.keyPressed(key, scanCode, modifiers);
    }
    if (selection.press(key)) {
      act(focused().orElseThrow(), action.get());
    }
    return true;
  }

  @Override
  public boolean keyReleased(final int key, final int scanCode, final int modifiers) {
    selection.release(key);
    return super.keyReleased(key, scanCode, modifiers);
  }

  private Optional<KeyAction> actionOf(final Target target, final int key) {
    return KeyAction.of(
        target,
        key,
        target instanceof Target.OfSkill(final Identifier id) && isPlaceable(id),
        carried.isPresent(),
        spots(scroll.heading()).isShown(target));
  }

  private void act(final Target target, final KeyAction action) {
    switch (target) {
      case Target.OfTab(final SkillTab chosen) -> choose(chosen);
      case final Target.OfSkill skill -> {
        switch (action) {
          case REVEAL -> reveal(skill);
          case PICK_UP -> pickUp(CarriedPower.ofSkill(skill.id()));
          default -> learn(skill.id());
        }
      }
      case Target.OfSlot(final int slot) -> {
        switch (action) {
          case PUT_DOWN -> putDown(OptionalInt.of(slot));
          case CLEAR -> clear(slot);
          default ->
              view.powerOn(slot).ifPresent(power -> pickUp(CarriedPower.ofSlot(power, slot)));
        }
      }
    }
  }

  private void clear(final int slot) {
    carried = Optional.empty();
    view.powerOn(slot)
        .ifPresent(power -> change(new CarriedPower.BarChange(slot, Optional.empty())));
  }

  private void pickUp(final CarriedPower power) {
    carried = Optional.of(power);
    view.bar()
        .map(power::firstSlot)
        .flatMap(slot -> part(new Target.OfSlot(slot)))
        .ifPresent(this::setInitialFocus);
  }

  private void putDown(final OptionalInt slot) {
    final Optional<CarriedPower> power = carried;
    carried = Optional.empty();
    power
        .flatMap(
            held ->
                slot.isPresent()
                    ? held.dropOn(view.bar().orElse(PowerBar.EMPTY), slot.getAsInt())
                    : held.dropOff())
        .ifPresent(this::change);
  }

  private void change(final CarriedPower.BarChange change) {
    final SkillPool pool = tab.pool();
    change
        .skill()
        .ifPresentOrElse(
            skill -> SkillRequests.placePower(pool, change.slot(), skill),
            () -> SkillRequests.clearSlot(pool, change.slot()));
    play(tab.theme().placeSound());
  }

  private void learn(final Identifier id) {
    final SkillView skill = view.skills().get(id);
    if (skill.isAvailable()) {
      SkillRequests.learn(id, skill.rank() + 1);
      play(tab.theme().learnSound());
    }
  }

  private void turn(final int by) {
    if (tabs.size() < 2) {
      return;
    }
    selection.useKeys();
    choose(tabs.get(Math.floorMod(tabs.indexOf(tab) + by, tabs.size())));
  }

  private void choose(final SkillTab chosen) {
    if (chosen != tab) {
      play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      show(chosen);
    }
  }

  private void show(final SkillTab chosen) {
    tab = chosen;
    scroll.jump(0.0, 0);
    selection.keepAcrossTabs(focused());
    super.clearAndInit();
  }

  private void play(final SoundInstance sound) {
    client.getSoundManager().play(sound);
  }

  private ScreenSpots spots(final int offset) {
    return new ScreenSpots(
        tabs, layout, tabRow, view.bar().isPresent(), SkillSpot.of(view, layout, offset));
  }

  private Optional<Target> pointed() {
    return selection.byMouse() ? spots(scroll.shown()).at(mouseX, mouseY) : Optional.empty();
  }

  private boolean isPointedAt(final Target target) {
    return pointed().filter(target::equals).isPresent();
  }

  private Optional<Target> focused() {
    return getFocused() instanceof final ScreenPart part
        ? Optional.of(part.target())
        : Optional.empty();
  }

  private Optional<ScreenPart> part(final Target target) {
    return children().stream()
        .filter(ScreenPart.class::isInstance)
        .map(ScreenPart.class::cast)
        .filter(part -> part.target().equals(target))
        .findFirst();
  }

  private OptionalInt aimedSlot() {
    if (selection.byMouse()) {
      return spots(scroll.shown()).slotAt(mouseX, mouseY);
    }
    return focused().orElse(null) instanceof Target.OfSlot(final int slot)
        ? OptionalInt.of(slot)
        : OptionalInt.empty();
  }

  record PressedPower(Identifier skill, double x, double y) {

    static final double MOVED = 3.0;

    boolean isMovedTo(final double newX, final double newY) {
      return Math.hypot(newX - x, newY - y) > MOVED;
    }
  }
}
