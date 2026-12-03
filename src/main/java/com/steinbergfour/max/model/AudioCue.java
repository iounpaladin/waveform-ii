package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record AudioCue(
        String id,
        String number,
        String name,
        String group,
        String hotkey,
        Note note,
        Mode mode,
        String output,
        List<FilterSpec> filters,
        List<Track> tracks) implements Cue {

    public AudioCue {
        filters = filters == null ? List.of() : List.copyOf(filters);
        tracks = tracks == null ? List.of() : List.copyOf(tracks);
    }

    public enum Mode {
        @JsonProperty("sequence") SEQUENCE,
        @JsonProperty("parallel") PARALLEL
    }
}
