package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.stream.Collectors;

public class Track{
    @JsonProperty("file") public String file;
    @JsonProperty("gain") public double gain;         // dB, defaults to 0 if absent
    @JsonProperty("loop") public boolean loop;         // defaults to false
    @JsonProperty("delay") public double delay;         // seconds, defaults to 0
    @JsonProperty("start") public Double start;         // nullable: trim in
    @JsonProperty("end") public Double end;           // nullable: trim out
    @JsonProperty("filters") public List<FilterSpec> filters;
    public Track() {
        this.filters = filters == null ? List.of() : List.copyOf(filters);
    }
    public Track(String file, double gain, boolean loop, double delay, Double start, Double end, List<FilterSpec> filters) {
        this.file = file;
        this.gain = gain;
        this.loop = loop;
        this.delay = delay;
        this.start = start;
        this.end = end;
        this.filters = filters == null ? List.of() : List.copyOf(filters);
    }

    public String file() {
        return this.file;
    }

    public String toString() {
        return String.format(
                "%s%s %s%.2fdB +%.2fs [%s:%s]",
                this.loop ? "@" : "",
                this.file,
                this.gain > 0 ? "+" : "",
                this.gain,
                this.delay,
                this.start == null ? "-" : this.start.toString(),
                this.end == null ? "-" : this.end.toString()
        );
    }

    public void stopLoop() {
        this.loop = false;
    }
}
