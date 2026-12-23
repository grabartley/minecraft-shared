package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.api.Skill;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@FunctionalInterface
public interface SkillNotes {

  List<Text> lines(PlayerEntity player, Identifier id, Skill skill);
}
