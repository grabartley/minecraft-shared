package com.grahambartley.shared.grapple.pull;

import java.util.function.BooleanSupplier;

public record Surroundings(
    boolean sameDimension, boolean targetHolds, boolean sneaking, BooleanSupplier clearToLand) {}
