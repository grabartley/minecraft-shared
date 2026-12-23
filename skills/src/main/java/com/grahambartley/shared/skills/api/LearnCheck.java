package com.grahambartley.shared.skills.api;

import java.util.Optional;

@FunctionalInterface
public interface LearnCheck {

  Optional<LearnRefusal> check(LearnAttempt attempt);
}
