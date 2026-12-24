package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.reload.Feeds;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class GunTooltip {

  static final String PREFIX = "item.gb_guns.";

  private GunTooltip() {}

  public static List<Text> of(final Identifier id, final ItemStack gun) {
    final GunData data =
        GunDefinitions.client().gun(id).isPresent()
            ? GunDefinitions.client()
            : GunDefinitions.server();
    final GunState state = GunComponents.state(gun);
    return data.gun(id)
        .map(
            spec ->
                lines(
                    spec,
                    StatChanges.apply(
                        spec.stats(), ResolvedGun.changes(data, id, spec, state, false)),
                    state))
        .orElse(List.of());
  }

  static List<Text> lines(final GunSpec spec, final GunStats stats, final GunState state) {
    final List<Text> lines = new ArrayList<>();
    lines.add(
        Text.translatable(PREFIX + "rounds", Feeds.loaded(spec, state), Feeds.capacity(spec, stats))
            .formatted(Formatting.GRAY));
    if (state.chambered()) {
      lines.add(
          Text.translatable(PREFIX + "ammo", state.chamber().getName()).formatted(Formatting.GRAY));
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
