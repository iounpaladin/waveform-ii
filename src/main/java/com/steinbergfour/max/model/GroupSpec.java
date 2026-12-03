package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GroupSpec(MixPolicy policy, Double duration, MixCurve curve) {
    public static enum MixPolicy {
        @JsonProperty("layer") LAYER,
        @JsonProperty("crossfade") CROSSFADE,
        @JsonProperty("wait") WAIT;
    }

    public static enum MixCurve {
        @JsonProperty("equalPower") EQUAL_POWER;
    }
}
