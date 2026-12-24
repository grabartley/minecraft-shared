package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.data.SkillDataCheck;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class SkillData {

  public static final RegistryKey<Registry<SkillTree>> TREES =
      RegistryKey.ofRegistry(SkillsModule.id("tree"));
  public static final RegistryKey<Registry<SkillBranch>> BRANCHES =
      RegistryKey.ofRegistry(SkillsModule.id("branch"));
  public static final RegistryKey<Registry<Skill>> SKILLS =
      RegistryKey.ofRegistry(SkillsModule.id("skill"));

  private static final Map<DynamicRegistryManager, SkillData> LOADED =
      Collections.synchronizedMap(new WeakHashMap<>());

  private final Map<Identifier, SkillTree> trees;
  private final Map<Identifier, SkillBranch> branches;
  private final Map<Identifier, Skill> skills;

  private SkillData(
      final Map<Identifier, SkillTree> trees,
      final Map<Identifier, SkillBranch> branches,
      final Map<Identifier, Skill> skills) {
    this.trees = Collections.unmodifiableMap(new TreeMap<>(trees));
    this.branches = sorted(branches, Comparator.comparingInt(SkillBranch::order));
    this.skills =
        sorted(skills, Comparator.comparingInt(Skill::column).thenComparingInt(Skill::row));
  }

  public static SkillData of(
      final Map<Identifier, SkillTree> trees,
      final Map<Identifier, SkillBranch> branches,
      final Map<Identifier, Skill> skills) {
    return new SkillData(trees, branches, skills);
  }

  public static SkillData of(final World world) {
    return of(world.getRegistryManager());
  }

  public static SkillData of(final DynamicRegistryManager registries) {
    return LOADED.computeIfAbsent(
        registries,
        manager ->
            new SkillData(
                entries(manager, TREES), entries(manager, BRANCHES), entries(manager, SKILLS)));
  }

  public Map<Identifier, SkillTree> trees() {
    return trees;
  }

  public Map<Identifier, SkillBranch> branches() {
    return branches;
  }

  public Map<Identifier, Skill> skills() {
    return skills;
  }

  public Optional<SkillTree> tree(final Identifier id) {
    return Optional.ofNullable(trees.get(id));
  }

  public Optional<SkillBranch> branch(final Identifier id) {
    return Optional.ofNullable(branches.get(id));
  }

  public Optional<Skill> skill(final Identifier id) {
    return Optional.ofNullable(skills.get(id));
  }

  public Optional<SkillBranch> branchOf(final Skill skill) {
    return branch(skill.branch());
  }

  public Optional<SkillTree> treeOf(final Skill skill) {
    return branchOf(skill).flatMap(branch -> tree(branch.tree()));
  }

  public boolean isTreeComplete(final Identifier tree, final PoolProgress progress) {
    final List<Map.Entry<Identifier, Skill>> learnable =
        skills.entrySet().stream()
            .filter(
                entry ->
                    branchOf(entry.getValue())
                        .filter(branch -> branch.learnable() && branch.tree().equals(tree))
                        .isPresent())
            .toList();
    return tree(tree).isPresent()
        && !learnable.isEmpty()
        && learnable.stream()
            .allMatch(entry -> progress.rank(entry.getKey()) >= entry.getValue().maxRank());
  }

  public List<String> problems() {
    return SkillDataCheck.problems(this);
  }

  private static <T> Map<Identifier, T> entries(
      final DynamicRegistryManager registries, final RegistryKey<Registry<T>> key) {
    final Map<Identifier, T> entries = new LinkedHashMap<>();
    registries
        .getOptional(key)
        .ifPresent(
            registry ->
                registry
                    .getEntrySet()
                    .forEach(entry -> entries.put(entry.getKey().getValue(), entry.getValue())));
    return entries;
  }

  private static <T> Map<Identifier, T> sorted(
      final Map<Identifier, T> entries, final Comparator<T> order) {
    final Map<Identifier, T> sorted = new LinkedHashMap<>();
    entries.entrySet().stream()
        .sorted(
            Map.Entry.<Identifier, T>comparingByValue(order)
                .thenComparing(Map.Entry.comparingByKey()))
        .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
    return Collections.unmodifiableMap(sorted);
  }
}
