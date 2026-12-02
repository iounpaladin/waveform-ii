package com.steinbergfour.max.model;

import java.util.List;
import java.util.stream.Collectors;

public record Track(
        String file,
        double gain,          // dB, defaults to 0 if absent
        boolean loop,         // defaults to false
        double delay,         // seconds, defaults to 0
        Double start,         // nullable: trim in
        Double end,           // nullable: trim out
        List<FilterSpec> filters) {

    public Track {
        filters = filters == null ? List.of() : List.copyOf(filters);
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
}
