package com.grahambartley.shared.skills;

import com.grahambartley.shared.skills.bar.BarChanges;
import com.grahambartley.shared.skills.data.SkillRegistries;
import com.grahambartley.shared.skills.effect.SkillModifiers;
import com.grahambartley.shared.skills.learn.SkillLearning;
import com.grahambartley.shared.skills.migration.OldSaves;
import com.grahambartley.shared.skills.power.Powers;
import com.grahambartley.shared.skills.progress.SkillProgress;
import net.fabricmc.api.ModInitializer;

public final class SkillsMod implements ModInitializer {

  @Override
  public void onInitialize() {
    SkillRegistries.register();
    SkillProgress.register();
    SkillModifiers.register();
    SkillLearning.register();
    BarChanges.register();
    Powers.register();
    OldSaves.register();
  }
}
