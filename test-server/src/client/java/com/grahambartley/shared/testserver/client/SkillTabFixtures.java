package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.SkillBackdrop;
import com.grahambartley.shared.skills.client.api.SkillBranchLook;
import com.grahambartley.shared.skills.client.api.SkillLineStyle;
import com.grahambartley.shared.skills.client.api.SkillStroke;
import com.grahambartley.shared.skills.client.api.SkillTab;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import com.grahambartley.shared.testserver.skills.CovenSkills;
import com.grahambartley.shared.testserver.skills.CrewSkills;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class SkillTabFixtures {

  private static final int CHALK = 0xE6EEFC;
  private static final int SOFT_CHALK = 0x9DB9E2;
  private static final int WARM_CHALK = 0xFFE9A8;
  private static final int PLANK = 16;

  private static final SkillTheme BLUEPRINT =
      SkillTheme.builder()
          .backdrop(
              SkillBackdrop.tiled(
                  Identifier.ofVanilla("textures/block/spruce_planks.png"), PLANK, PLANK))
          .panel(sprite("panel"))
          .header(sprite("header"))
          .tooltip(sprite("tooltip"))
          .point(Identifier.ofVanilla("textures/item/paper.png"))
          .experience(sprite("header"), sprite("experience"))
          .scroller(sprite("scroller_track"), sprite("scroller"), sprite("scroller_hovered"))
          .tabs(sprite("tab"), sprite("tab_hovered"), sprite("tab_selected"))
          .frames(24, sprite("learned"), sprite("available"), sprite("locked"))
          .pips(sprite("pip"), sprite("empty_pip"))
          .slots(sprite("slot"), sprite("empty_slot"), sprite("lifted_slot"), sprite("target_slot"))
          .lines(
              SkillLineStyle.of(
                  SkillStroke.textured(2, sprite("faint_chalk_across"), sprite("faint_chalk_down"))
                      .dashed(4, 3),
                  SkillStroke.textured(2, sprite("chalk_across"), sprite("chalk_down"))))
          .textColours(WARM_CHALK, CHALK, SOFT_CHALK)
          .stateColours(WARM_CHALK, 0xA8F0B0, 0xFFA8A0)
          .rules(0xFF9DB9E2, 0xFF163665)
          .shade(0xC0163665)
          .focus(0xFFFFE9A8)
          .sounds(
              () -> PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F),
              () -> PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PUT, 1.2F))
          .build();

  private SkillTabFixtures() {}

  static void register() {
    SkillTab.builder(
            CrewSkills.POOL,
            Text.translatable("gb_test_crew.skills.name"),
            Identifier.ofVanilla("textures/item/spyglass.png"))
        .title(Text.translatable("gb_test_crew.skills.title"))
        .theme(BLUEPRINT)
        .refuseWhen(
            player ->
                CrewSkills.POOL.isEnabled(player)
                    ? Optional.empty()
                    : Optional.of(Text.translatable("gb_test_crew.skills.off")))
        .footer(
            1,
            player ->
                List.of(
                    Text.translatable(
                        "gb_test_crew.skills.footer",
                        PlayerSkills.progress(player, CrewSkills.POOL).ranks().size())))
        .register();
    covenTab(CovenSkills.NIGHT, "night", "textures/item/bone.png");
    covenTab(CovenSkills.DAY, "day", "textures/item/stick.png");
  }

  private static void covenTab(final SkillPool pool, final String name, final String icon) {
    SkillTab.builder(
            pool, Text.translatable("gb_test_coven." + name + ".name"), Identifier.ofVanilla(icon))
        .title(Text.translatable("gb_test_coven." + name + ".title"))
        .refuseWhen(
            player ->
                player.isSpectator()
                    ? Optional.of(Text.translatable("gb_test_coven.spectating"))
                    : Optional.empty())
        .branchLook(
            (player, branch) ->
                PlayerSkills.progress(player, pool).ranks().isEmpty()
                    ? SkillBranchLook.PLAIN
                    : SkillBranchLook.CHOSEN)
        .notes(
            (player, id, skill) ->
                skill.extra().get(CovenSkills.STAGE).stream()
                    .<Text>map(level -> Text.translatable("gb_test_coven.level", level))
                    .toList())
        .register();
  }

  private static Identifier sprite(final String name) {
    return Identifier.of(CrewSkills.NAMESPACE, "skills/" + name);
  }
}
