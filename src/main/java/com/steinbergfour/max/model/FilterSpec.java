package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;

public record FilterSpec(
        String preset,      // set for {"preset": "distant"}
        FilterType type,    // set for inline filters
        Double freq,
        Double q,
        Double gain) {

    public boolean isPresetRef() { return preset != null; }

    public String toString() {
        if (this.preset != null && !this.preset.isEmpty()) {
            return this.preset;
        } else {
            return String.format("Type: %s, Freq: %s, q: %s, gain: %s", this.type, this.freq, this.q, this.gain);
        }
    }

    public enum FilterType {
        @JsonProperty("lowpass")   LOWPASS,
        @JsonProperty("highpass")  HIGHPASS,
        @JsonProperty("peak")      PEAK,
        @JsonProperty("lowshelf")  LOWSHELF,
        @JsonProperty("highshelf") HIGHSHELF,
        @JsonProperty("notch")     NOTCH,
        @JsonProperty("fader")     FADER,
    }
}
