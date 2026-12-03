package com.coolstuff.sand.api.dto;

/** Boxed coordinates so a missing or null x/y is rejected instead of defaulting to 0. */
public record PlaceParticleRequest(Integer x, Integer y, String type) {}
