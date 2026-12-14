package com.beachape.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/// Sanity check that `Instant` fields work via `readTreeAsValue(jsonNode, Instant.class)`
/// with Jackson 3's built-in `java.time` support (no `JavaTimeModule` to register).
public record InstantRequest(@JsonProperty("timestamp") Instant timestamp) implements ApiModel {}
