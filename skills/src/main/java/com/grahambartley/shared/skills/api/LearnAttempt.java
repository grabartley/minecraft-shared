package com.grahambartley.shared.skills.api;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public record LearnAttempt(
    PlayerEntity player,
    SkillPool pool,
    PoolProgress progress,
    Identifier skillId,
    Skill skill,
    SkillBranch branch,
    int rank) {}
