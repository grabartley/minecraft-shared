package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.api.ConfigValues;
import java.util.function.Predicate;

public record SettingRule(Predicate<ConfigValues> holds, String reasonKey) {}
