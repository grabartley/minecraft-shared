package com.grahambartley.shared.skills;

import com.google.gson.JsonParser;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.api.TestEffect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;

public final class TestData {

  public static final SkillPool POOL =
      SkillPool.builder(id("pool"), new PointCurve(10, 0.0)).register();

  private final Map<Identifier, SkillTree> trees = new HashMap<>();
  private final Map<Identifier, SkillBranch> branches = new HashMap<>();
  private final Map<Identifier, Skill> skills = new HashMap<>();

  public static Identifier id(final String path) {
    return Identifier.of("test", path);
  }

  public static <T> T parse(final Codec<T> codec, final String json) {
    return codec.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
  }

  public static TestData oneBranch() {
    return new TestData().tree("tree", "{pool:'test:pool'}").branch("branch", "{tree:'test:tree'}");
  }

  public static PoolProgress learned(final PoolProgress progress, final String... skills) {
    final List<LearnedSkill> learned = new ArrayList<>(progress.learned());
    Stream.of(skills).forEach(skill -> learned.add(new LearnedSkill(id(skill), 1)));
    return progress.withLearned(learned);
  }

  public TestData tree(final String name, final String json) {
    trees.put(id(name), parse(SkillTree.CODEC, json));
    return this;
  }

  public TestData branch(final String name, final String json) {
    branches.put(id(name), parse(SkillBranch.CODEC, json));
    return this;
  }

  public TestData skill(final String name, final String json) {
    skills.put(id(name), parse(Skill.CODEC, json));
    return this;
  }

  public TestData skill(final String name, final int column, final int row, final String... needs) {
    return skillIn("branch", name, column, row, needs);
  }

  public TestData skillIn(
      final String branch,
      final String name,
      final int column,
      final int row,
      final String... needs) {
    return skill(
        name,
        "{branch:'test:%s',icon:'test:icon',column:%d,row:%d,requires:[%s],ranks:[{cost:1}]}"
            .formatted(
                branch,
                column,
                row,
                Stream.of(needs)
                    .map(need -> "'test:" + need + "'")
                    .collect(Collectors.joining(","))));
  }

  public TestData power(final String name, final int row, final String fields) {
    return powerIn("branch", name, row, fields);
  }

  public TestData powerIn(
      final String branch, final String name, final int row, final String fields) {
    TestEffect.TYPE.id();
    return skill(
        name,
        "{branch:'test:%s',icon:'test:icon',column:0,row:%d,ranks:[{cost:1}],power:{effects:[%s]%s}}"
            .formatted(branch, row, TestEffect.JSON, fields));
  }

  public SkillData build() {
    return SkillData.of(trees, branches, skills);
  }
}
