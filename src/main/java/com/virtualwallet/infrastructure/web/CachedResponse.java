package com.virtualwallet.infrastructure.web;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CachedResponse(
        @JsonProperty("status") int status,
        @JsonProperty("body") String body) {
}
