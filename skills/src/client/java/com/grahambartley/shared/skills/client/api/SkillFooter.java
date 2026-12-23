package com.grahambartley.shared.skills.client.api;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

@FunctionalInterface
public interface SkillFooter {

  List<Text> lines(PlayerEntity player);
}
