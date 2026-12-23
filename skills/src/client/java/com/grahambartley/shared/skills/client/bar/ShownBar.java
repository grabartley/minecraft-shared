package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.entity.player.PlayerEntity;

record ShownBar(SkillPool page, int number, int pages, PowerBar bar) {

  static Optional<ShownBar> of(final PlayerEntity player) {
    final List<SkillPool> pages = PlayerPowers.pages(player);
    return PowerKeys.page(pages)
        .map(
            page ->
                new ShownBar(
                    page, pages.indexOf(page) + 1, pages.size(), PlayerPowers.bar(player, page)))
        .filter(shown -> shown.slots() > 0);
  }

  int slots() {
    return IntStream.range(0, PowerBar.SLOTS)
        .filter(slot -> bar.get(slot).isPresent())
        .map(slot -> slot + 1)
        .max()
        .orElse(0);
  }
}
