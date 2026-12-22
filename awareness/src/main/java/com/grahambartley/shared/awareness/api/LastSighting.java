package com.grahambartley.shared.awareness.api;

import net.minecraft.util.math.Vec3d;

public record LastSighting(Vec3d at, long tick, double value) {}
