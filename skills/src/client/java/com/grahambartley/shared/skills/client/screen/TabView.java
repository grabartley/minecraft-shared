package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.client.api.SkillBranchLook;
import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

record TabView(
    SkillData data,
    SkillTab tab,
    List<Band> bands,
    Map<Identifier, SkillView> skills,
    Map<Identifier, SkillBranchLook> looks,
    PoolProgress progress,
    int pointCost,
    Optional<PowerBar> bar,
    List<Text> footer) {

  static TabView of(final PlayerEntity player, final SkillTab tab) {
    final List<Band> bands = bands(player, tab);
    final PoolProgress progress = PlayerSkills.progress(player, tab.pool());
    final Map<Identifier, SkillView> skills = new LinkedHashMap<>();
    final Map<Identifier, SkillBranchLook> looks = new LinkedHashMap<>();
    for (final Band band : bands) {
      looks.put(band.id(), tab.branchLook(player, band.id()));
      band.skills()
          .forEach(
              (id, skill) ->
                  skills.put(
                      id,
                      SkillView.of(
                          id, skill, progress.rank(id), PlayerSkills.refusal(player, id))));
    }
    return new TabView(
        SkillData.of(player.getWorld()),
        tab,
        bands,
        skills,
        looks,
        progress,
        tab.pool().curve(player).cost(progress.earned()),
        Optional.of(tab.pool())
            .filter(pool -> PlayerPowers.pages(player).contains(pool))
            .map(pool -> PlayerPowers.bar(player, pool)),
        tab.footer(player));
  }

  static List<Band> bands(final PlayerEntity player, final SkillTab tab) {
    return Band.of(SkillData.of(player.getWorld()), tab.pool().id(), tree -> tree.isOpenTo(player));
  }

  boolean hasShapeOf(final TabView other) {
    return tab == other.tab
        && bands.equals(other.bands)
        && bar.isPresent() == other.bar.isPresent();
  }

  Optional<Identifier> powerOn(final int slot) {
    return bar.flatMap(powers -> powers.get(slot)).filter(data.skills()::containsKey);
  }

  Optional<Skill> onSlot(final int slot) {
    return powerOn(slot).flatMap(data::skill);
  }
}
