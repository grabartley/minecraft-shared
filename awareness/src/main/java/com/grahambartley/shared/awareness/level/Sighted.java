package com.grahambartley.shared.awareness.level;

import net.minecraft.util.math.Vec3d;

public record Sighted(Vec3d at, long tick, double value) {}
