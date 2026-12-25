package com.grahambartley.shared.journal.client.page;

import com.grahambartley.shared.journal.client.api.LivePage;
import com.grahambartley.shared.journal.client.api.PageView;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import vazkii.patchouli.api.IComponentRenderContext;
import vazkii.patchouli.api.ICustomComponent;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.client.book.gui.GuiBook;

public final class LivePageComponent implements ICustomComponent {

  private static final Map<String, Supplier<LivePage>> PAGES = new ConcurrentHashMap<>();

  private String live;
  private transient LivePage page;

  public static void register(final Identifier type, final Supplier<LivePage> page) {
    PageTemplate.register(type, LivePageComponent.class, "live", type.toString());
    add(type, page);
  }

  static void add(final Identifier type, final Supplier<LivePage> page) {
    PAGES.put(type.toString(), page);
  }

  @Override
  public void onVariablesAvailable(
      final UnaryOperator<IVariable> lookup, final RegistryWrapper.WrapperLookup registries) {
    page = PAGES.get(live).get();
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
    final PageMouse mouse = PageMouse.of(context.getGui(), mouseX, mouseY);
    page.draw(
        PageView.of(
            graphics,
            context,
            MathHelper.floor(mouse.x()),
            MathHelper.floor(mouse.y()),
            tickDelta));
  }

  @Override
  public boolean mouseClicked(
      final IComponentRenderContext context,
      final double mouseX,
      final double mouseY,
      final int mouseButton) {
    final PageMouse mouse = PageMouse.of(context.getGui(), mouseX, mouseY);
    return mouse.within(PageView.WIDTH, PageView.HEIGHT)
        && page.click(context, mouse.x(), mouse.y(), mouseButton);
  }

  private record PageMouse(double x, double y) {

    static PageMouse of(final Screen book, final double givenX, final double givenY) {
      final GuiBook open = (GuiBook) book;
      return new PageMouse(open.getRelativeX(givenX), open.getRelativeY(givenY));
    }

    boolean within(final int width, final int height) {
      return x >= 0 && x < width && y >= 0 && y < height;
    }
  }
}
