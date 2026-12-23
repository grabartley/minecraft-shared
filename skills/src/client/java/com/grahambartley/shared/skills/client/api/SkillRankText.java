package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.client.screen.RankLines;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@FunctionalInterface
public interface SkillRankText {

  SkillRankText FROM_DATA = (player, id, skill, rank) -> RankLines.of(skill, rank);

  List<Text> lines(PlayerEntity player, Identifier id, Skill skill, int rank);
}
