package com.grahambartley.shared.journal.client.page;

import com.grahambartley.shared.journal.client.api.PlateStyle;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class PlateStyles {

  private static final Map<Identifier, PlateStyle> STYLES = new ConcurrentHashMap<>();

  private PlateStyles() {}

  public static void set(final Identifier book, final PlateStyle style) {
    STYLES.put(book, style);
  }

  static PlateStyle of(@Nullable final Identifier book) {
    return book == null ? PlateStyle.AS_DRAWN : STYLES.getOrDefault(book, PlateStyle.AS_DRAWN);
  }
}
