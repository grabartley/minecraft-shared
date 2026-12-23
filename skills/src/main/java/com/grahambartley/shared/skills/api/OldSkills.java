package com.grahambartley.shared.skills.api;

import java.util.Optional;
import net.minecraft.entity.Entity;

public interface OldSkills<T> {

  Optional<T> take(Entity entity);
}
