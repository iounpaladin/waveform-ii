package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ActionParams(
        Double toGain,
        Double duration,
        Curve curve,
        boolean thenStop) {

    public String stringify() {
        StringBuilder sb = new StringBuilder();

        if (this.toGain != null) {
            sb.append("Gain: ");
            sb.append(this.toGain);
            sb.append(" ");
        }

        if (this.duration != null) {
            sb.append("Duration: ");
            sb.append(this.toGain);
            sb.append(" ");
        }

        if (this.curve != null) {
            sb.append("Curve: ");
            sb.append(this.curve);
            sb.append(" ");
        }

        sb.append("Then Stop: ");
        sb.append(this.thenStop);

        return sb.toString();
    }

    public enum Curve {
        @JsonProperty("linear") LINEAR,
        @JsonProperty("log")    LOG,
        @JsonProperty("cubic")  CUBIC
    }
}
