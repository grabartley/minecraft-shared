package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;

record NightbornSave(Tree vampire, Tree hunter) {

  static final Identifier ID = Identifier.of("nightborn", "skills");
  static final DataKey<List<Identifier>> BLOODLINES =
      DataKey.of(CovenSkills.id("bloodlines"), Identifier.CODEC.listOf());

  static final Codec<NightbornSave> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Tree.CODEC
                          .optionalFieldOf("vampire", Tree.EMPTY)
                          .forGetter(NightbornSave::vampire),
                      Tree.CODEC
                          .optionalFieldOf("hunter", Tree.EMPTY)
                          .forGetter(NightbornSave::hunter))
                  .apply(instance, NightbornSave::new));

  record Tree(
      int earned,
      float experience,
      List<LearnedSkill> bought,
      List<Identifier> bloodlines,
      Optional<PowerBar> bar,
      int revision) {

    static final Tree EMPTY = new Tree(0, 0.0F, List.of(), List.of(), Optional.empty(), 0);

    static final Codec<Tree> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.INT.optionalFieldOf("earned", 0).forGetter(Tree::earned),
                        Codec.FLOAT.optionalFieldOf("experience", 0.0F).forGetter(Tree::experience),
                        LearnedSkill.CODEC
                            .listOf()
                            .optionalFieldOf("bought", List.of())
                            .forGetter(Tree::bought),
                        Identifier.CODEC
                            .listOf()
                            .optionalFieldOf("bloodlines", List.of())
                            .forGetter(Tree::bloodlines),
                        PowerBar.CODEC.optionalFieldOf("bar").forGetter(Tree::bar),
                        Codec.INT.optionalFieldOf("revision", 0).forGetter(Tree::revision))
                    .apply(instance, Tree::new));

    PoolProgress toProgress() {
      final PoolProgress progress =
          PoolProgress.EMPTY
              .withEarned(earned)
              .withExperience(experience)
              .withLearned(bought)
              .withNote(BLOODLINES, bloodlines)
              .withRevision(revision);
      return bar.map(progress::withBar).orElse(progress);
    }
  }
}
