package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillTab;
import net.minecraft.util.Identifier;

sealed interface Target {

  record OfTab(SkillTab tab) implements Target {}

  record OfSkill(Identifier id) implements Target {}

  record OfSlot(int slot) implements Target {}
}
