package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.data.Feed;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.reload.Feeds;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class GunTooltip {

  static final String PREFIX = "item.grahambartley_guns.";

  private GunTooltip() {}

  public static List<Text> lines(final GunSpec spec, final GunStats stats, final GunState state) {
    final List<Text> lines = new ArrayList<>();
    lines.add(
        Text.translatable(
                PREFIX + "rounds", Feeds.loaded(spec, state), Feeds.capacity(spec, stats, state))
            .formatted(Formatting.GRAY));
    if (state.chambered()) {
      lines.add(
          Text.translatable(PREFIX + "ammo", state.chamber().getName()).formatted(Formatting.GRAY));
    }
    if (spec.feed() == Feed.MAGAZINE && state.magazine().isEmpty()) {
      lines.add(Text.translatable(PREFIX + "no_magazine").formatted(Formatting.DARK_GRAY));
    }
    if (spec.charge().isPresent()) {
      lines.add(
          Text.translatable(PREFIX + "charge", state.charge(), stats.integer(GunStat.CHARGE_SHOTS))
              .formatted(Formatting.GRAY));
    }
    if (state.jammed()) {
      lines.add(Text.translatable(PREFIX + "jammed").formatted(Formatting.RED));
    }
    state
        .mods()
        .forEach(
            (slot, mod) ->
                lines.add(
                    Text.translatable(
                            PREFIX + "mod",
                            Text.translatableWithFallback(PREFIX + "slot." + slot, slot),
                            mod.getName())
                        .formatted(Formatting.BLUE)));
    return lines;
  }
}
